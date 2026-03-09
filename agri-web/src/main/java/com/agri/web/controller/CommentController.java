package com.agri.web.controller;

import com.agri.common.result.Result;
import com.agri.service.dto.CommentDTO;
import com.agri.service.service.impl.CommentServiceImpl;
import com.agri.service.vo.CommentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "评论管理")
@RestController
@RequestMapping("/api/comment")
@RequiredArgsConstructor
public class CommentController {
    private final CommentServiceImpl commentService;

    @Operation(summary = "发表评论")
    @PostMapping("/publish")
    public Result<String> publish(@RequestBody CommentDTO dto) {
        commentService.publish(dto);
        return Result.success("评论成功");
    }

    @Operation(summary = "获取评论列表")
    @GetMapping("/list")
    public Result<List<CommentVO>> list(@RequestParam String type, @RequestParam Long id) {
        return Result.success(commentService.getList(type, id));
    }
}
