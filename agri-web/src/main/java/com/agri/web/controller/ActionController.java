package com.agri.web.controller;

import com.agri.common.result.Result;
import com.agri.service.service.impl.UserActionServiceImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "互动操作")
@RestController
@RequestMapping("/api/action")
@RequiredArgsConstructor
public class ActionController {
    private final UserActionServiceImpl actionService;

    @Operation(summary = "点赞/取消点赞")
    @PostMapping("/like")
    public Result<Boolean> like(@RequestParam String type, @RequestParam Long id) {
        boolean isLiked = actionService.toggleAction("LIKE", type, id);
        return Result.success(isLiked);
    }

    @Operation(summary = "收藏/取消收藏")
    @PostMapping("/collect")
    public Result<Boolean> collect(@RequestParam String type, @RequestParam Long id) {
        boolean isCollected = actionService.toggleAction("COLLECT", type, id);
        return Result.success(isCollected);
    }
}