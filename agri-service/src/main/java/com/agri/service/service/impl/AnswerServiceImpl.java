package com.agri.service.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.agri.common.context.UserContext;
import com.agri.common.exception.BusinessException;
import com.agri.service.dto.AnswerDTO;
import com.agri.service.entity.Answer;
import com.agri.service.entity.Question;
import com.agri.service.entity.User;
import com.agri.service.mapper.AnswerMapper;
import com.agri.service.mapper.QuestionMapper;
import com.agri.service.mapper.UserMapper;
import com.agri.service.vo.AnswerVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AnswerServiceImpl extends ServiceImpl<AnswerMapper, Answer> {

    private final QuestionServiceImpl questionService;
    private final UserMapper userMapper;
    private final PointServiceImpl pointServiceImpl;
    private final NotificationServiceImpl notificationService;
    private final QuestionMapper questionMapper;

    /**
     * 提交回答
     */
    public void publish(AnswerDTO dto) {
        // 1. 先校验问题是否存在
        Question question = questionMapper.selectById(dto.getQuestionId());
        if (question == null) {
            throw new BusinessException("问题不存在，无法回答");
        }


        Answer answer = new Answer();
        answer.setQuestionId(dto.getQuestionId());
        answer.setContent(dto.getContent());
        answer.setUserId(UserContext.getUserId());
        answer.setIsAccepted(false);

        this.save(answer);

        // === 新增代码：给提问者发通知 ===

        if (!question.getUserId().equals(UserContext.getUserId())) {
            notificationService.send(
                    question.getUserId(), // 接收者：提问人
                    UserContext.getUserId(), // 发送者：回答人
                    "REPLY",
                    "有人回答了你的问题",
                    dto.getContent().length() > 20 ? dto.getContent().substring(0, 20) + "..." : dto.getContent(),
                    question.getId()
            );
        }
    }

    /**
     * 采纳回答 (只有提问者能操作)
     */
    @Transactional(rollbackFor = Exception.class)
    public void accept(Long answerId) {

        Long currentUserId = UserContext.getUserId();

        // 1. 查回答
        Answer answer = this.getById(answerId);

        if (answer.getUserId().equals(currentUserId)) {
            throw new BusinessException("不能采纳自己的回答");
        }

        if (answer == null) throw new BusinessException("回答不存在");
        if (answer.getIsAccepted()) throw new BusinessException("该回答已被采纳");

        // 2. 查问题
        Question question = questionService.selectById(answer.getQuestionId());
        if (!question.getUserId().equals(currentUserId)) {
            throw new BusinessException("无权操作，你不是提问者");
        }
        if (question.getStatus() == 1) { // 1=已解决
            throw new BusinessException("该问题已解决，不可重复采纳");
        }

        // 3. 更新回答状态
        answer.setIsAccepted(true);
        this.updateById(answer);

        // 4. 更新问题状态 (设为已解决)
        question.setStatus(1);
        questionService.updateById(question);

        // 5. 结算积分 (把悬赏分给回答者)
        if (question.getRewardPoints() > 0) {
            //User answerUser = userService.selectById(answer.getUserId());
            //answerUser.setPoints(answerUser.getPoints() + question.getRewardPoints());
            pointServiceImpl.addPoints(answer.getUserId(), question.getRewardPoints(), "reward", "回答问题");
            //userService.updateById(answerUser);
            // TODO: 最好记一笔流水
        }

        // === 新增代码：给回答者发通知 ===
        notificationService.send(
                answer.getUserId(), // 接收者：回答的人
                currentUserId,      // 发送者：提问的人
                "ACCEPT",
                "你的回答被采纳了",
                "恭喜获得悬赏积分 + " + question.getRewardPoints(),
                question.getId()
        );
    }

    public Page<AnswerVO> getAnswerPage(Page<Answer> pageParam, Long questionId) {
        // 1. 查 Answer 表
        LambdaQueryWrapper<Answer> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Answer::getQuestionId, questionId)
                .orderByDesc(Answer::getIsAccepted) // 采纳的排最前面
                .orderByDesc(Answer::getCreatedAt); // 其他的按时间倒序

        Page<Answer> answerPage = this.page(pageParam, wrapper);

        // 2. 转换成 VO (注入用户信息)
        return convertToVO(answerPage);
    }

    // 辅助方法：把 Answer Page 转成 AnswerVO Page
    private Page<AnswerVO> convertToVO(Page<Answer> page) {
        Page<AnswerVO> voPage = new Page<>();
        BeanUtil.copyProperties(page, voPage, "records"); // 复制分页元数据

        List<Answer> records = page.getRecords();
        if (records.isEmpty()) {
            return voPage;
        }

        // 批量查出所有回答者的 User 信息
        Set<Long> userIds = records.stream().map(Answer::getUserId).collect(Collectors.toSet());
        List<User> users = userMapper.selectBatchIds(userIds);
        // 转成 Map 方便查找: key=userId, value=User
        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

        // 组装 VO
        List<AnswerVO> voList = records.stream().map(answer -> {
            AnswerVO vo = new AnswerVO();
            BeanUtil.copyProperties(answer, vo);

            // 填入用户信息
            User u = userMap.get(answer.getUserId());
            if (u != null) {
                vo.setNickname(u.getNickname());
                vo.setAvatar(u.getAvatar());
            }
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }
}