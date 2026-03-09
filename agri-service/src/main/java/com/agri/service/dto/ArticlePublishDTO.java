package com.agri.service.dto;
import lombok.Data;

@Data
public class ArticlePublishDTO {
    private String title;
    private Long categoryId;
    private String summary;
    private String content;
    private String coverImage;
}
