package com.agri.service.entity;



import com.baomidou.mybatisplus.annotation.*;
import com.baomidou.mybatisplus.extension.handlers.JacksonTypeHandler;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName(value = "questions", autoResultMap = true)
public class Question {
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;
    private Long userId;
    private Long categoryId;
    private String title;
    private String content;

    @TableField(typeHandler = JacksonTypeHandler.class)
    private List<String> images;

    // 修复：正确的悬赏积分字段
    @TableField("reward_points")
    private Integer rewardPoints;

    // 修复：正确的状态字段
    private Integer status; // 0:待解决

    private String aiAnswer;

    @TableField("ai_status")
    private Integer aiStatus; // 0:未生成 1:成功 2:失败

    @TableField("view_count")
    private Integer viewCount;

    @TableField("like_count")
    private Integer likeCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
