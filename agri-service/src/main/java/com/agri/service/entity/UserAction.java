package com.agri.service.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("user_actions")
public class UserAction {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private String actionType; // LIKE (点赞), COLLECT (收藏)
    private String targetType; // ARTICLE, QUESTION
    private Long targetId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}