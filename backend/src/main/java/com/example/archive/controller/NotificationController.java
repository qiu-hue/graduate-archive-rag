package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.Notification;
import com.example.archive.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationMapper notificationMapper;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        LambdaQueryWrapper<Notification> w = new LambdaQueryWrapper<>();
        w.eq(Notification::getUserId, auth.getPrincipal());
        w.orderByDesc(Notification::getCreatedAt);
        Page<Notification> p = notificationMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @GetMapping("/unread-count")
    public Result<Integer> unreadCount(Authentication auth) {
        long count = notificationMapper.selectCount(
            new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, auth.getPrincipal())
                .eq(Notification::getIsRead, false));
        return Result.ok((int) count);
    }

    @PutMapping("/{id}/mark-read")
    public Result<Void> markRead(@PathVariable Long id) {
        Notification n = notificationMapper.selectById(id);
        if (n != null) { n.setIsRead(true); notificationMapper.updateById(n); }
        return Result.ok(null);
    }

    @PutMapping("/mark-all-read")
    public Result<Void> markAllRead(Authentication auth) {
        LambdaQueryWrapper<Notification> w = new LambdaQueryWrapper<>();
        w.eq(Notification::getUserId, auth.getPrincipal()).eq(Notification::getIsRead, false);
        for (Notification n : notificationMapper.selectList(w)) {
            n.setIsRead(true);
            notificationMapper.updateById(n);
        }
        return Result.ok(null);
    }
}
