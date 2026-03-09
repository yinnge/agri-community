package com.agri.web.controller;

import com.agri.common.result.Result;
import com.agri.service.entity.User;
import com.agri.service.mapper.UserMapper;
import com.agri.service.vo.UserRankVO;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Controller
@RestController
@RequestMapping("/api/rank")
@RequiredArgsConstructor
public class RankController {
    private final UserMapper userMapper;
    @GetMapping("/points")
    public Result<List<UserRankVO>> points(@RequestParam(defaultValue = "50") Integer limit) {
        List<User> users = userMapper.selectList(
                new LambdaQueryWrapper<User>()
                        .ne(User::getRole, "ADMIN")
                        .orderByDesc(User::getPoints)
                        .last("limit " + Math.max(1, Math.min(limit, 200)))
        );
        List<UserRankVO> list = users.stream().map(u -> {
            UserRankVO vo = new UserRankVO();
            vo.setId(u.getId());
            vo.setNickname(u.getNickname());
            vo.setAvatar(u.getAvatar());
            vo.setPoints(u.getPoints());
            return vo;
        }).toList();
        return Result.success(list);
    }
}
