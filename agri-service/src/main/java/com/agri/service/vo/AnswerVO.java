package com.agri.service.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class AnswerVO {
    private Long id;
    private String content;
    private Boolean isAccepted;
    private LocalDateTime createdAt;

    // 回答者的信息 (这是 VO 比 Entity 多出来的核心)
    private Long userId;
    private String nickname;
    private String avatar;
}