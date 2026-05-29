package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.RewardPunishment;
import com.example.archive.mapper.RewardPunishmentMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rewards")
@RequiredArgsConstructor
public class RewardController {

    private final RewardPunishmentMapper rewardMapper;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long studentId) {
        LambdaQueryWrapper<RewardPunishment> w = new LambdaQueryWrapper<>();
        if (studentId != null) w.eq(RewardPunishment::getStudentId, studentId);
        w.orderByDesc(RewardPunishment::getIssueDate);
        Page<RewardPunishment> p = rewardMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @PostMapping
    @PreAuthorize("hasRole('COUNSELOR')")
    public Result<Void> create(@Valid @RequestBody RewardPunishment reward) {
        rewardMapper.insert(reward);
        return Result.ok(null);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('COUNSELOR')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RewardPunishment reward) {
        reward.setId(id);
        rewardMapper.updateById(reward);
        return Result.ok(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COUNSELOR')")
    public Result<Void> delete(@PathVariable Long id) {
        rewardMapper.deleteById(id);
        return Result.ok(null);
    }
}
