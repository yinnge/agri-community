package com.agri.service.dto;
import lombok.Data;
import java.util.List;

@Data
public class QuestionPublishDTO {
    private String title;
    private Long categoryId;
    private String content;

    // 图片URL列表 (用于前端展示)
    private List<String> imageUrls;

    // Dify 需要的文件信息 (如果用户上传了图片用于诊断)
    private String difyFileId;
    private String difyFileName;

    private Integer rewardPoints; // 悬赏积分
}
