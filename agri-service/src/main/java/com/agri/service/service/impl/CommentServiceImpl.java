package com.agri.service.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.agri.common.context.UserContext;
import com.agri.service.dto.CommentDTO;
import com.agri.service.entity.Comment;
import com.agri.service.entity.User;
import com.agri.service.mapper.CommentMapper;
import com.agri.service.mapper.UserMapper;
import com.agri.service.vo.CommentVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl extends ServiceImpl<CommentMapper, Comment> {

    public void publish(CommentDTO dto) {
        Comment comment = new Comment();
        comment.setUserId(UserContext.getUserId());
        comment.setTargetType(dto.getTargetType());
        comment.setTargetId(dto.getTargetId());
        comment.setContent(dto.getContent());
        this.save(comment);
    }

        @Autowired
        private UserMapper userMapper;

        public List<CommentVO> getList(String type, Long id) {

            // 查询某个对象的评论列表
            // 这里需要关联查询 User 表获取头像昵称
            // 建议自己写 Mapper XML 或者用 MP 的连表插件
            // 简单做法：先查 Comment List，再循环填用户信息 (数据量小的时候可以)

            // 1. 查评论
            List<Comment> list = this.list(new LambdaQueryWrapper<Comment>()
                    .eq(Comment::getTargetType, type)
                    .eq(Comment::getTargetId, id)
                    .orderByDesc(Comment::getCreatedAt));

            if (list.isEmpty()) return Collections.emptyList();

            // 2. 提取所有 userId (去重)
            Set<Long> userIds = list.stream()
                    .map(Comment::getUserId)
                    .collect(Collectors.toSet());

            // 3. 批量查用户 (只查一次数据库)
            // select * from user where id in (1, 2, 3...)
            List<User> users = userMapper.selectBatchIds(userIds);
            Map<Long, User> userMap = users.stream()
                    .collect(Collectors.toMap(User::getId, u -> u));

            // 2. 转 VO 并填用户信息
            return list.stream().map(c -> {
                CommentVO vo = new CommentVO();
                BeanUtil.copyProperties(c, vo);

                User user = userMapper.selectById(c.getUserId());
                if (user != null) {
                    vo.setNickname(user.getNickname());
                    vo.setAvatar(user.getAvatar());
                }else {
                    vo.setNickname("未知用户");
                }
                return vo;
            }).collect(Collectors.toList());
        }
    }
