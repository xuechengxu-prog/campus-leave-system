package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.dto.response.NotificationResponseDTO;
import com.example.campusleave.service.NotificationService;
import com.example.campusleave.util.CurrentUserUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Notification", description = "站内通知")
@RestController
@RequestMapping("/api/v1/notification")
public class NotificationController {

    @Resource
    private NotificationService notificationService;

    @Operation(summary = "通知列表")
    @GetMapping("list")
    public Result<List<NotificationResponseDTO>> list(@RequestParam(defaultValue = "50") Integer limit) {
        return Result.ok(notificationService.list(CurrentUserUtil.getUserId(), limit));
    }

    @Operation(summary = "未读数量")
    @GetMapping("unread-count")
    public Result<Long> unreadCount() {
        return Result.ok(notificationService.unreadCount(CurrentUserUtil.getUserId()));
    }

    @Operation(summary = "标记已读")
    @PostMapping("{id}/read")
    public Result<Void> markRead(@PathVariable Long id) {
        notificationService.markRead(id, CurrentUserUtil.getUserId());
        return Result.ok();
    }

    @Operation(summary = "全部已读")
    @PostMapping("read-all")
    public Result<Void> markAllRead() {
        notificationService.markAllRead(CurrentUserUtil.getUserId());
        return Result.ok();
    }
}
