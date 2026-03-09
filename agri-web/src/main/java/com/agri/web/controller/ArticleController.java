package com.agri.web.controller;

import cn.hutool.core.bean.BeanUtil;
import com.agri.common.context.UserContext;
import com.agri.common.result.Result;
import com.agri.service.dto.ArticlePublishDTO;
import com.agri.service.entity.Article;
import com.agri.service.entity.User;
import com.agri.service.service.impl.ArticleServiceImpl;
import com.agri.service.service.impl.UserActionServiceImpl;
import com.agri.service.service.impl.UserServiceImpl;
import com.agri.service.vo.ArticleVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "文章管理")
@RestController
@RequestMapping("/api/article")
@RequiredArgsConstructor
public class ArticleController {
    private final ArticleServiceImpl articleService;
    private final UserServiceImpl userService;
    private final UserActionServiceImpl userActionService;


    @Operation(summary = "发布文章")
    @PostMapping("/publish")
    public Result<Long> publish(@RequestBody ArticlePublishDTO dto) {
        Long id =articleService.publish(dto);
        return Result.success(id);
    }

    @Operation(summary = "文章列表 (分页)")
    @GetMapping("/list")
    public Result<Page<ArticleVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {

        Page<ArticleVO> result = articleService.getPage(page, size, categoryId, keyword);
        return Result.success(result);
    }

    @Operation(summary = "删除文章 (管理员/作者)")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable Long id) {
        Long userId = UserContext.getUserId();
        User user = userService.getById(userId);
        Article article = articleService.getById(id);

        // 权限校验：要么是管理员，要么是作者本人
        if (!"ADMIN".equals(user.getRole()) && !article.getUserId().equals(userId)) {
            return Result.error(403, "无权删除");
        }

        articleService.removeById(id);
        return Result.success("删除成功");
    }

    @Operation(summary = "文章详情")
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        Article article = articleService.getDetail(id);
        if (article == null) return Result.error("文章不存在");

        // 转 VO
        // 注意：这里需要你有个方法把 Entity 转 VO，或者手动 copy
        ArticleVO vo = BeanUtil.copyProperties(article, ArticleVO.class);
        // 补全用户信息... (略，假设 Service 已处理)

        // 🔥 查询当前用户的交互状态
        boolean isLiked = false;
        boolean isCollected = false;
        Long userId = null;
        try {
            userId = UserContext.getUserId(); // 尝试获取用户ID
        } catch (Exception e) {} // 没登录就不查

        if (userId != null) {
            isLiked = userActionService.hasAction("LIKE", "ARTICLE", id);
            isCollected = userActionService.hasAction("COLLECT", "ARTICLE", id);
        }

        // 封装返回
        Map<String, Object> map = new HashMap<>();
        map.put("article", vo); // 文章详情
        map.put("isLiked", isLiked); // 是否点赞
        map.put("isCollected", isCollected); // 是否收藏

        return Result.success(map);
    }
}