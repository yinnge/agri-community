package com.agri.service.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.agri.common.context.UserContext;
import com.agri.service.dto.ArticlePublishDTO;
import com.agri.service.entity.Article;
import com.agri.service.entity.User;
import com.agri.service.mapper.ArticleMapper;
import com.agri.service.mapper.UserMapper;
import com.agri.service.vo.ArticleVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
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
public class ArticleServiceImpl extends ServiceImpl<ArticleMapper, Article> {

    private final UserMapper userMapper; // 用于加积分
    private final PointServiceImpl pointServiceImpl;
    private final ArticleMapper articleMapper;

    @Transactional(rollbackFor = Exception.class)
    public Long publish(ArticlePublishDTO dto) {
        Long userId = UserContext.getUserId();

        // 1. 保存文章
        Article article = new Article();
        BeanUtil.copyProperties(dto, article);
        article.setUserId(userId);
        article.setViewCount(0);
        article.setLikeCount(0);
        this.save(article);

        // 2. 奖励积分 (假设发文章+10分)
//        User user = userMapper.selectById(userId);
//        if (user != null) {
//            user.setPoints(user.getPoints() + 10);
//            userMapper.updateById(user);
//            // TODO: 这里最好记录一条 point_records 流水，为了进度先省略
//        }
        pointServiceImpl.addPoints(userId,10,"PUBLISH_ARTICLE","发布文章奖励");

        return article.getId();
    }

    /**
     * 获取文章详情 (增加阅读量)
     */
    public Article getDetail(Long id) {
        Article article = this.getById(id);
        if (article != null) {
            // 使用 SQL 原子更新：update article set view_count = view_count + 1 where id = ?
            LambdaUpdateWrapper<Article> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Article::getId, id)
                    .setSql("view_count = view_count + 1");
            articleMapper.update(null, updateWrapper);

            // 内存对象也要加一下，否则返回给前端的是旧数据
            article.setViewCount(article.getViewCount() + 1);

            this.updateById(article);
        }
        return article;
    }


    /**
     * 分页查询文章 (带作者信息)
     */
    public Page<ArticleVO> getPage(int page, int size, Long categoryId, String keyword) {
        // 1. 查数据库 (Article)
        Page<Article> pageInfo = new Page<>(page, size);
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(categoryId != null, Article::getCategoryId, categoryId);
        wrapper.like(keyword != null && !keyword.isBlank(), Article::getTitle, keyword);
        wrapper.orderByDesc(Article::getCreatedAt);

        this.page(pageInfo, wrapper);

        // 2. 转 VO (核心逻辑)
        return convertToVO(pageInfo);
    }

    // 辅助方法：Article -> ArticleVO

    public Page<ArticleVO> convertToVO(Page<Article> page) {
        Page<ArticleVO> voPage = new Page<>();
        BeanUtil.copyProperties(page, voPage, "records");

//        List<ArticleVO> list = page.getRecords().stream().map(e -> BeanUtil.copyProperties(e, ArticleVO.class)).toList();
//        voPage.setRecords(list);
//        return voPage;

        List<Article> records = page.getRecords();
        if (records.isEmpty()) {
            return voPage;
        }

        // 2.1 批量查作者
        Set<Long> userIds = records.stream().map(Article::getUserId).collect(Collectors.toSet());
        List<User> users = userMapper.selectBatchIds(userIds);
        Map<Long, User> userMap = users.stream().collect(Collectors.toMap(User::getId, u -> u));

        // 2.2 组装
        List<ArticleVO> voList = records.stream().map(article -> {
            ArticleVO vo = new ArticleVO();
            BeanUtil.copyProperties(article, vo);

            // 填入作者信息
            User u = userMap.get(article.getUserId());
            if (u != null) {
                vo.setAuthorName(u.getNickname()); // 注意这里用 nickname
                vo.setAuthorAvatar(u.getAvatar());
                // vo.setUserId(article.getUserId()) 已经在 copyProperties 里拷过去了
            } else {
                // 防御性代码：万一用户被删了
                vo.setAuthorName("未知用户");
            }
            return vo;
        }).collect(Collectors.toList());

        voPage.setRecords(voList);
        return voPage;
    }


}