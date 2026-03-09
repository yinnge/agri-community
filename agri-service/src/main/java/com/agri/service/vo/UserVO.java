package com.agri.service.vo;
import lombok.Data;

@Data
public class UserVO {
    private Long id;
    private String username;
    private String nickname;
    private String avatar;
    private String token; // 登录成功带上Token
    private Integer points;
}