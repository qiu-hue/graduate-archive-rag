package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.Grade;
import com.example.archive.entity.Student;
import com.example.archive.mapper.GradeMapper;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.security.SecurityUtils;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeMapper gradeMapper;
    private final StudentMapper studentMapper;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) Long studentId,
            @RequestParam(required = false) String semester) {
        LambdaQueryWrapper<Grade> w = new LambdaQueryWrapper<>();
        if (studentId != null) w.eq(Grade::getStudentId, studentId);
        if (semester != null) w.eq(Grade::getSemester, semester);

        String currentRole = SecurityUtils.getCurrentRole();
        if ("COUNSELOR".equals(currentRole) || "REVIEWER".equals(currentRole)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) {
                w.apply("student_id IN (SELECT id FROM students WHERE college = {0})", userCollege);
            }
        }

        w.orderByDesc(Grade::getCreatedAt);
        Page<Grade> p = gradeMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Void> create(@Valid @RequestBody Grade grade) {
        gradeMapper.insert(grade);
        return Result.ok(null);
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Map<String, Object>> batchImport(@RequestBody List<Map<String, Object>> list) {
        int success = 0, fail = 0;
        for (Map<String, Object> m : list) {
            try {
                String studentNo = (String) m.get("studentNo");
                Student s = studentMapper.selectOne(new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, studentNo));
                if (s == null) { fail++; continue; }
                Grade g = new Grade();
                g.setStudentId(s.getId());
                g.setCourseName((String) m.get("courseName"));
                g.setCourseCode((String) m.getOrDefault("courseCode", ""));
                g.setCourseNature((String) m.getOrDefault("courseNature", "必修"));
                g.setScore(String.valueOf(m.getOrDefault("score", "0")));
                g.setCredit(m.get("credit") != null ? Double.valueOf(m.get("credit").toString()) : 0);
                g.setExamType((String) m.getOrDefault("examType", ""));
                g.setAcademicYear((String) m.getOrDefault("academicYear", ""));
                g.setTerm(String.valueOf(m.getOrDefault("term", "1")));
                g.setSemester((String) m.get("semester"));
                gradeMapper.insert(g);
                success++;
            } catch (Exception e) { fail++; }
        }
        return Result.ok(Map.of("success", success, "fail", fail));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Void> delete(@PathVariable Long id) {
        gradeMapper.deleteById(id);
        return Result.ok(null);
    }
}
