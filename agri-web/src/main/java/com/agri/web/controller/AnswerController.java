package com.agri.web.controller;

import com.agri.common.result.Result;
import com.agri.service.dto.AnswerDTO;
import com.agri.service.entity.Answer;
import com.agri.service.service.impl.AnswerServiceImpl;
import com.agri.service.vo.AnswerVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "回答管理")
@RestController
@RequestMapping("/api/answer")
@RequiredArgsConstructor
public class AnswerController {
    private final AnswerServiceImpl answerService;

    @Operation(summary = "提交回答")
    @PostMapping("/publish")
    public Result<String> publish(@RequestBody AnswerDTO dto) {
        answerService.publish(dto);
        return Result.success("回答成功");
    }

    @Operation(summary = "采纳回答 (提问者专用)")
    @PostMapping("/{id}/accept")
    public Result<String> accept(@PathVariable Long id) {
        answerService.accept(id);
        return Result.success("已采纳");
    }

    @Operation(summary = "获取回答列表 (分页)")
    @GetMapping("/list")
    public Result<Page<AnswerVO>> list(
            @RequestParam Long questionId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {

        Page<Answer> pageParam = new Page<>(page, size);
        Page<AnswerVO> result = answerService.getAnswerPage(pageParam, questionId);
        return Result.success(result);
    }
}