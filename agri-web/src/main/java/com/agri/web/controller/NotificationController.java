package com.agri.web.controller;

import com.agri.common.context.UserContext;
import com.agri.common.result.Result;
import com.agri.service.entity.Notification;
import com.agri.service.service.impl.NotificationServiceImpl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@Tag(name = "消息通知")
@RestController
@RequestMapping("/api/notify")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationServiceImpl notificationService;

    @Operation(summary = "获取未读数量 (红点)")
    @GetMapping("/unread-count")
    public Result<Long> getUnreadCount() {
        return Result.success(notificationService.getUnreadCount(UserContext.getUserId()));
    }

    @Operation(summary = "获取消息列表 (分页)")
    @GetMapping("/list")
    public Result<Page<Notification>> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size) {
        Long userId = UserContext.getUserId();
        Page<Notification> pageParam = new Page<>(page, size);

        LambdaQueryWrapper<Notification> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Notification::getUserId, userId)
                .orderByDesc(Notification::getIsRead) // 未读的排前面 (false < true? 不，一般是按时间)
                .orderByDesc(Notification::getCreatedAt); // 还是按时间倒序好

        return Result.success(notificationService.page(pageParam, wrapper));
    }

    @Operation(summary = "一键已读")
    @PostMapping("/read-all")
    public Result<String> readAll() {
        notificationService.markAllAsRead(UserContext.getUserId());
        return Result.success("操作成功");
    }
}
