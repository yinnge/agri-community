package com.agri.service.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("articles")
public class Article {
    // 🔥 修改点 1：把 IdType.AUTO 改为 IdType.ASSIGN_ID (使用雪花算法，解决主键冲突)
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Long categoryId;
    private String title;
    private String summary;
    private String content; // 富文本
    private String coverImage;
    private Integer viewCount;
    // 🔥 修改点 2：加上这个注解，强行指定数据库列名为 like_count
    // 这样无论数据库是 likecount 还是 like_count，MP 都能找到
    @TableField("like_count")
    private Integer likeCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}