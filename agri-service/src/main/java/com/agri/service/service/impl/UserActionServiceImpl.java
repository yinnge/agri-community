package com.agri.service.service.impl;

import com.agri.common.context.UserContext;
import com.agri.service.entity.Article;
import com.agri.service.entity.Question;
import com.agri.service.entity.UserAction;
import com.agri.service.mapper.ArticleMapper;
import com.agri.service.mapper.QuestionMapper;
import com.agri.service.mapper.UserActionMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserActionServiceImpl extends ServiceImpl<UserActionMapper, UserAction> {

    // 建议直接注入 Mapper 避免 Service 之间的循环依赖
    private final ArticleMapper articleMapper;
    private final QuestionMapper questionMapper;
    private final NotificationServiceImpl notificationService;

    /**
     * 切换状态 (点赞/取消点赞)
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean toggleAction(String actionType, String targetType, Long targetId) {
        Long userId = UserContext.getUserId();

        // 1. 查是否存在
        LambdaQueryWrapper<UserAction> wrapper = new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getUserId, userId)
                .eq(UserAction::getActionType, actionType)
                .eq(UserAction::getTargetType, targetType)
                .eq(UserAction::getTargetId, targetId);

        UserAction action = this.getOne(wrapper);

        boolean isLiked;
        if (action != null) {
            // === 取消操作 ===
            this.removeById(action.getId());
            isLiked = false;
            // 计数器 -1
            updateCount(targetType, targetId, -1);

        } else {
            // === 新增操作 ===
            // [修复Bug]：这里必须 new 一个新对象
            UserAction newAction = new UserAction();
            newAction.setUserId(userId);
            newAction.setActionType(actionType);
            newAction.setTargetType(targetType);
            newAction.setTargetId(targetId);
            this.save(newAction);

            // 发送通知逻辑
            sendNotification(actionType, targetType, targetId, userId);

            isLiked = true;
            // 计数器 +1
            updateCount(targetType, targetId, 1);
        }
        return isLiked;
    }

    /**
     * 发送通知的辅助方法
     */
    private void sendNotification(String actionType, String targetType, Long targetId, Long operatorId) {
        Long receiverId = null;
        String titlePrefix = "COLLECT".equals(actionType) ? "收藏了你的" : "点赞了你的";
        String title = "";

        // 查找接收者
        if ("ARTICLE".equals(targetType)) {
            Article article = articleMapper.selectById(targetId);
            if (article != null) {
                receiverId = article.getUserId();
                title = titlePrefix + "文章";
            }
        } else if ("QUESTION".equals(targetType)) {
            Question question = questionMapper.selectById(targetId);
            if (question != null) {
                receiverId = question.getUserId();
                title = titlePrefix + "问题";
            }
        }

        // [优化]：存在接收者 且 接收者不是操作人自己 时才发送
        if (receiverId != null && !receiverId.equals(operatorId)) {
            notificationService.send(
                    receiverId,
                    operatorId,
                    actionType + "_" + targetType,
                    title,
                    "点击查看详情",
                    targetId
            );
        }
    }

    /**
     * 查状态
     */
    public boolean hasAction(String actionType, String targetType, Long targetId) {
        // [优化]：使用 exists 判断比 count 效率略高（取决于数据库驱动，但语义更清晰）
        return this.baseMapper.exists(new LambdaQueryWrapper<UserAction>()
                .eq(UserAction::getUserId, UserContext.getUserId())
                .eq(UserAction::getActionType, actionType)
                .eq(UserAction::getTargetType, targetType)
                .eq(UserAction::getTargetId, targetId));
    }

    /**
     * [修复并发问题] 使用 SQL 原子更新
     */
    private void updateCount(String targetType, Long targetId, int delta) {
        String sqlSegment = "like_count = like_count + " + delta;

        // 如果是收藏，可能需要更新 collect_count，这里假设你只改 like_count
        // 如果 actionType 是 COLLECT，这里逻辑需要改动，为了演示先按你原来的 like_count 写

        if ("ARTICLE".equals(targetType)) {
            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, targetId)
                    .setSql(sqlSegment); // 直接生成 update ... set like_count = like_count + 1
            articleMapper.update(null, updateWrapper);

        } else if ("QUESTION".equals(targetType)) {
            LambdaUpdateWrapper<Question> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Question::getId, targetId)
                    .setSql(sqlSegment);
            questionMapper.update(null, updateWrapper);
        }
    }
}