package com.agri.service.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fhs.core.trans.vo.TransPojo;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("users")
public class User implements TransPojo {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private String username;
    private String password;
    private String nickname;
    private String avatar;
    private String role; // USER, ADMIN
    private Integer points;
    private Integer level;
    // 对应 SQL: created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    @TableField(fill = FieldFill.INSERT) // 插入时自动填充
    private LocalDateTime createdAt;

    // 对应 SQL: updated_at ...
    @TableField(fill = FieldFill.INSERT_UPDATE) // 插入和更新时自动填充
    private LocalDateTime updatedAt;
}