package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.Grade;
import com.example.archive.mapper.GradeMapper;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeMapper gradeMapper;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String semester) {
        LambdaQueryWrapper<Grade> w = new LambdaQueryWrapper<>();
        if (studentId != null) w.eq(Grade::getStudentId, studentId);
        if (semester != null) w.eq(Grade::getSemester, semester);
        w.orderByDesc(Grade::getCreatedAt);
        Page<Grade> p = gradeMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @PostMapping
    @PreAuthorize("hasRole('COUNSELOR')")
    public Result<Void> create(@Valid @RequestBody Grade grade) {
        gradeMapper.insert(grade);
        return Result.ok(null);
    }

    @PostMapping("/import")
    @PreAuthorize("hasRole('COUNSELOR')")
    public Result<Map<String, Object>> batchImport(@RequestBody List<Grade> grades) {
        int success = 0, fail = 0;
        for (Grade g : grades) {
            try {
                gradeMapper.insert(g);
                success++;
            } catch (Exception e) {
                fail++;
            }
        }
        return Result.ok(Map.of("success", success, "fail", fail));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('COUNSELOR')")
    public Result<Void> delete(@PathVariable Long id) {
        gradeMapper.deleteById(id);
        return Result.ok(null);
    }
}
