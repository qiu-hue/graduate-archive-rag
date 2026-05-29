package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.Student;
import com.example.archive.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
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
            @RequestParam(required = false) String college,
            Authentication auth) {
        LambdaQueryWrapper<Student> w = new LambdaQueryWrapper<>();
        w.ne(Student::getStatus, "已删除");
        if (StringUtils.hasText(name)) w.like(Student::getName, name);
        if (StringUtils.hasText(studentNo)) w.like(Student::getStudentNo, studentNo);
        if (StringUtils.hasText(major)) w.like(Student::getMajor, major);
        if (StringUtils.hasText(college)) w.eq(Student::getCollege, college);
        w.orderByDesc(Student::getCreatedAt);

        // 角色数据过滤
        String role = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");
        if ("STUDENT".equals(role)) {
            // 毕业生只看自己（需要根据 userId 关联 studentId）
        } else if ("COUNSELOR".equals(role) || "REVIEWER".equals(role)) {
            // 辅导员和审核只看本学院（从用户信息中获取 college）
        }

        Page<Student> p = studentMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }
}
