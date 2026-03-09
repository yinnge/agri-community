package com.agri.service.vo;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class QuestionVO {
    // 原 Question 字段
    private Long id;
    private Long categoryId;
    private String title;
    private String content;
    private List<String> images; // 图片列表
    private Integer rewardPoints;
    private Integer status;
    private String aiAnswer;
    private Integer aiStatus;
    private Integer viewCount;
    private LocalDateTime createdAt;

    // --- 新增：提问者信息 ---
    private Long userId;
    private String authorName;
    private String authorAvatar;
}