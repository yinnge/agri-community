package com.agri.service.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notifications")
public class Notification {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;    // 接收通知的人
    private Long senderId;  // 触发通知的人 (点赞的人/回答的人)
    private String title;   // 标题
    private String content; // 内容
    private String type;    // LIKE_ARTICLE, LIKE_QUESTION, REPLY, SYSTEM
    private Long targetId;  // 文章ID 或 问题ID (方便前端跳过去)
    private Boolean isRead; // 是否已读

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
