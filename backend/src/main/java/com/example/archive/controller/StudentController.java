package com.example.archive.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.Student;
import com.example.archive.service.impl.StudentService;
import com.example.archive.service.impl.SystemLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;
    private final SystemLogService systemLogService;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String college,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        Page<Student> p = studentService.page(page, size, name, studentNo, college, status, sortField, sortOrder);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        return Result.ok(studentService.getDetail(id));
    }

    @PostMapping("/lookup")
    public Result<Map<String, Object>> lookup(@RequestBody Map<String, List<String>> body) {
        List<String> studentNos = body.getOrDefault("studentNos", List.of());
        return Result.ok(studentService.lookupByStudentNos(studentNos));
    }

    @PostMapping("/import")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Map<String, Object>> batchImport(@RequestBody List<Student> students) {
        int success = 0, fail = 0;
        for (Student s : students) {
            try {
                studentService.create(s);
                success++;
            } catch (Exception e) {
                fail++;
            }
        }
        systemLogService.record("IMPORT", "STUDENT", "导入学生：成功 " + success + " 条，失败 " + fail + " 条");
        return Result.ok(Map.of("success", success, "fail", fail));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        studentService.delete(id);
        systemLogService.record("DELETE", "STUDENT", "删除或离校学生：ID=" + id);
        return Result.ok(null);
    }
}
