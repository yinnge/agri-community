package com.agri.service.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("comments")
public class Comment {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;

    // 目标类型: ARTICLE, QUESTION, ANSWER
    private String targetType;
    private Long targetId;

    private String content;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}