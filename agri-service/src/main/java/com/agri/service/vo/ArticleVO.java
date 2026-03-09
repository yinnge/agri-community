package com.agri.service.vo;

import com.agri.service.entity.User;
import com.fhs.core.trans.anno.Trans;
import com.fhs.core.trans.constant.TransType;
import com.fhs.core.trans.vo.VO;
import lombok.Data;

import java.time.LocalDateTime;


@Data
public class ArticleVO implements VO
{
    // 原 Article 字段

    private Long id;
    private Long categoryId; // 分类ID也留着，万一前端要跳转分类
    private String title;
    private String summary;
    private String content; // 列表页其实可以不传 content 以节省流量，看你需求，这里先留着
    private String coverImage;
    private Integer viewCount;
    private Integer likeCount;
    private LocalDateTime createdAt;

    // --- 新增：作者信息 ---
    @Trans(type= TransType.SIMPLE,refs = {"authorName","authorAvatar"}, fields= {"username","avatar"},target = User.class)
    private Long userId;       // 点击头像跳转用
    private String authorName;   // 显示用 (对应 User.nickname)
    private String authorAvatar; // 显示用 (对应 User.avatar)
}