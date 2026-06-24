package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.RewardPunishment;
import com.example.archive.mapper.RewardPunishmentMapper;
import com.example.archive.security.SecurityUtils;
import com.example.archive.service.impl.SystemLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/rewards")
@RequiredArgsConstructor
public class RewardController {

    private final RewardPunishmentMapper rewardMapper;
    private final SystemLogService systemLogService;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long studentId) {
        LambdaQueryWrapper<RewardPunishment> w = new LambdaQueryWrapper<>();
        if (studentId != null) w.eq(RewardPunishment::getStudentId, studentId);

        String currentRole = SecurityUtils.getCurrentRole();
        if ("STUDENT".equals(currentRole)) {
            Long currentStudentId = SecurityUtils.getCurrentStudentId();
            if (currentStudentId == null || currentStudentId <= 0) {
                return Result.fail(403, "当前账号未关联学生信息");
            }
            if (studentId != null && !currentStudentId.equals(studentId)) {
                return Result.fail(403, "无权查看其他学生奖惩记录");
            }
            w.eq(RewardPunishment::getStudentId, currentStudentId);
        } else if ("COUNSELOR".equals(currentRole) || "REVIEWER".equals(currentRole)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) {
                w.apply("student_id IN (SELECT id FROM students WHERE college = {0})", userCollege);
            }
        }

        w.orderByDesc(RewardPunishment::getIssueDate);
        Page<RewardPunishment> p = rewardMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Void> create(@Valid @RequestBody RewardPunishment reward) {
        rewardMapper.insert(reward);
        systemLogService.record("CREATE", "STUDENT", "新增奖惩记录：学生ID=" + reward.getStudentId() + "，名称=" + reward.getName());
        return Result.ok(null);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody RewardPunishment reward) {
        reward.setId(id);
        rewardMapper.updateById(reward);
        systemLogService.record("UPDATE", "STUDENT", "修改奖惩记录：ID=" + id);
        return Result.ok(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Void> delete(@PathVariable Long id) {
        rewardMapper.deleteById(id);
        systemLogService.record("DELETE", "STUDENT", "删除奖惩记录：ID=" + id);
        return Result.ok(null);
    }
}
