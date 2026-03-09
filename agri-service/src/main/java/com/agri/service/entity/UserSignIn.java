package com.agri.service.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("user_sign_ins")
public class UserSignIn {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private LocalDate signDate;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}