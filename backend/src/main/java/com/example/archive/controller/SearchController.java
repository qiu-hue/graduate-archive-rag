package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.AppConstants;
import com.example.archive.common.Result;
import com.example.archive.entity.Student;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final StudentMapper studentMapper;

    @GetMapping
    public Result<Map<String, Object>> search(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String major,
            @RequestParam(required = false) String college) {
        LambdaQueryWrapper<Student> w = new LambdaQueryWrapper<>();
        w.ne(Student::getStatus, AppConstants.StudentStatus.DELETED);
        if (StringUtils.hasText(name)) w.like(Student::getName, name);
        if (StringUtils.hasText(studentNo)) w.like(Student::getStudentNo, studentNo);
        if (StringUtils.hasText(major)) w.like(Student::getMajor, major);
        if (StringUtils.hasText(college)) w.eq(Student::getCollege, college);

        String role = SecurityUtils.getCurrentRole();
        if (AppConstants.Role.STUDENT.equals(role)) {
            Long studentId = SecurityUtils.getCurrentStudentId();
            if (studentId != null && studentId > 0) w.eq(Student::getId, studentId);
        } else if (AppConstants.Role.COUNSELOR.equals(role) || AppConstants.Role.REVIEWER.equals(role)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) w.eq(Student::getCollege, userCollege);
        }

        w.orderByDesc(Student::getCreatedAt);
        Page<Student> p = studentMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }
}
