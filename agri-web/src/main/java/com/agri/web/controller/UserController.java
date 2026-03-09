package com.agri.web.controller;

import com.agri.common.result.Result;
import com.agri.service.dto.UserLoginDTO;
import com.agri.service.dto.UserRegisterDTO;
import com.agri.service.service.impl.PointServiceImpl;
import com.agri.service.service.impl.UserServiceImpl;
import com.agri.service.vo.ArticleVO;
import com.agri.service.vo.QuestionVO;
import com.agri.service.vo.UserVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户管理")
@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserServiceImpl userService;

    @Operation(summary = "注册")
    @PostMapping("/register")
    public Result<String> register(@RequestBody UserRegisterDTO dto) {
        userService.register(dto);
        return Result.success("注册成功");
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<UserVO> login(@RequestBody UserLoginDTO dto) {
        UserVO vo = userService.login(dto);
        return Result.success(vo);
    }

    @Autowired
    private PointServiceImpl pointService;

    @Operation(summary = "每日签到")
    @PostMapping("/sign-in")
    public Result<Integer> signIn() {
        int points = pointService.signIn();
        return Result.success(points);
    }


    @Operation(summary = "我的-收藏问题")
    @GetMapping("/my/collected-questions")
    public Result<Page<QuestionVO>> myCollectedQuestions(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.getMyCollectedQuestions(page, size));
    }

    @Operation(summary = "我的-收藏文章")
    @GetMapping("/my/collected-Articles")
    public Result<Page<ArticleVO>> MyCollectedArticles(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.getMyCollectedArticles(page, size));
    }

    @Operation(summary = "我的-发布文章")
    @GetMapping("/my/Published-Articles")
    public Result<Page<ArticleVO>> MyPublishedArticles(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.getMyPublishedArticles(page, size));
    }

    @Operation(summary = "我的-发布问题")
    @GetMapping("/my/Published-Questions")
    public Result<Page<QuestionVO>> MyPublishedQuestions(@RequestParam(defaultValue = "1") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return Result.success(userService.getMyPublishedQuestions(page, size));
    }

}