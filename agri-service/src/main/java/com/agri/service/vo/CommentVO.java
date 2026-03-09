package com.agri.service.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CommentVO {
    private Long id;
    private String content;
    private LocalDateTime createdAt;
    // 评论者信息
    private Long userId;
    private String nickname;
    private String avatar;
}