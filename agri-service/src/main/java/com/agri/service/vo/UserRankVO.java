package com.agri.service.vo;

import lombok.Data;

@Data
public class UserRankVO {
    private Long id;
    private String nickname;
    private String avatar;
    private Integer points;
}
