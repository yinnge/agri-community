package com.agri.service.dto;
import lombok.Data;

@Data
public class CommentDTO {
    private String targetType; // 'ARTICLE', 'ANSWER'
    private Long targetId;
    private String content;
}