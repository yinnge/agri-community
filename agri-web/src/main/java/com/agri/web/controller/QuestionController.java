package com.agri.web.controller;

import com.agri.common.context.UserContext;
import com.agri.common.result.Result;
import com.agri.service.dto.QuestionPublishDTO;
import com.agri.service.entity.Question;
import com.agri.service.entity.User;
import com.agri.service.service.impl.ArticleServiceImpl;
import com.agri.service.service.impl.QuestionServiceImpl;
import com.agri.service.service.impl.UserServiceImpl;
import com.agri.service.vo.QuestionVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Tag(name = "问答社区")
@RestController
@RequestMapping("/api/question")
@RequiredArgsConstructor
public class QuestionController {

    private final QuestionServiceImpl questionService;
    private final UserServiceImpl userServiceImpl;
    private final ArticleServiceImpl articleService;


    @Operation(summary = "1. 发布问题 (返回ID, 不等AI)")
    @PostMapping("/publish")
    public Result<Long> publish(@RequestBody QuestionPublishDTO dto) {
        // 这里只存库，速度极快
        Long questionId = questionService.publishFast(dto);
        return Result.success(questionId);
    }

    @Operation(summary = "2. 获取 AI 回答流 (SSE)")
    @GetMapping(value = "/{id}/ai-stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter getAiStream(
            @PathVariable Long id,
            @RequestParam(required = false) String difyFileId,
            @RequestParam(required = false) String difyFileName) {

        // 前端发布完拿到 ID 后，立马调这个接口，同时把刚才的文件 ID 再传回来
        return questionService.streamAiAnswer(id, difyFileId, difyFileName);
    }

    @Operation(summary = "获取详情")
    @GetMapping("/{id}")
    public Result<Question> getDetail(@PathVariable Long id) {
        Question q = questionService.getById(id);
        // 🔥【修复】如果查不到，返回 null，或者抛异常
        if (q == null) {
            // 也可以 throw new BusinessException("问题不存在");
            return Result.success(null);
        }
        return Result.success(questionService.getById(id));
    }

    @Operation(summary = "问题 (分页)")
    @GetMapping("/list")
    public Result<Page<QuestionVO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String keyword) {

        Page<QuestionVO> result = questionService.getPage(page, size, categoryId);
        return Result.success(result);
    }

    @Operation(summary = "删除问题 (管理员/作者)")
    @DeleteMapping("/{id}")
    public Result<String> delete(@PathVariable String id) {
        Long userId = UserContext.getUserId();
        User user = userServiceImpl.getById(userId);
        Question q = questionService.getById(Long.valueOf(id));
        if (q == null) return Result.error("问题不存在");
        if (!"ADMIN".equals(user.getRole()) && !q.getUserId().equals(userId)) {
            return Result.error(403, "无权删除");
        }
        questionService.removeById(q.getId());
        return Result.success("删除成功");
    }
}