package com.agri.service.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("answers")
public class Answer {
    // 🔥 修改：使用雪花算法
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long questionId;
    private Long userId;
    private String content;

    // MP 会自动将 isAccepted 映射为 is_accepted，无需额外注解
    private Boolean isAccepted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
