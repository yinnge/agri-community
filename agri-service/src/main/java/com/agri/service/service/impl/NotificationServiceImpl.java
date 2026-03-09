package com.agri.service.service.impl;

import com.agri.service.entity.Notification;
import com.agri.service.mapper.NotificationMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl extends ServiceImpl<NotificationMapper, Notification> {

    /**
     * 发送通知 (通用方法)
     */
    @Async // 建议加上异步，发通知不应该阻塞主业务（点赞/评论）
    public void send(Long receiverId, Long senderId, String type, String title, String content, Long targetId) {
        // 1. 自己给自己点赞/评论，不用发通知
        if (receiverId.equals(senderId)) {
            return;
        }

        Notification n = new Notification();
        n.setUserId(receiverId);
        n.setSenderId(senderId);
        n.setType(type);
        n.setTitle(title);
        n.setContent(content);
        n.setTargetId(targetId);
        n.setIsRead(false);

        this.save(n);
    }

    /**
     * 获取未读数量 (给前端红点用)
     */
    public long getUnreadCount(Long userId) {
        return this.count(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, false));
    }

    /**
     * 标记全部已读 (点进消息中心时调用)
     */
    public void markAllAsRead(Long userId) {
        Notification update = new Notification();
        update.setIsRead(true);

        this.update(update, new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, userId)
                .eq(Notification::getIsRead, false));
    }
}