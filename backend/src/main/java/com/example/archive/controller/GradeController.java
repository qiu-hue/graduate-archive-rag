package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.AppConstants;
import com.example.archive.common.Result;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.Grade;
import com.example.archive.entity.Student;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.GradeMapper;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.security.SecurityUtils;
import com.example.archive.service.impl.SystemLogService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeMapper gradeMapper;
    private final StudentMapper studentMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final SystemLogService systemLogService;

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
        if ("STUDENT".equals(currentRole)) {
            Long currentStudentId = SecurityUtils.getCurrentStudentId();
            if (currentStudentId == null || currentStudentId <= 0) {
                return Result.fail(403, "当前账号未关联学生信息");
            }
            if (studentId != null && !currentStudentId.equals(studentId)) {
                return Result.fail(403, "无权查看其他学生成绩");
            }
            w.eq(Grade::getStudentId, currentStudentId);
        } else if ("COUNSELOR".equals(currentRole) || "REVIEWER".equals(currentRole)) {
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
        systemLogService.record("CREATE", "STUDENT", "新增成绩：学生ID=" + grade.getStudentId() + "，课程=" + grade.getCourseName());
        return Result.ok(null);
    }

    @PostMapping("/import")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Map<String, Object>> batchImport(@RequestBody List<Map<String, Object>> list) {
        int success = 0, fail = 0;
        List<String> failDetails = new ArrayList<>();
        String currentRole = SecurityUtils.getCurrentRole();
        String userCollege = SecurityUtils.getCurrentCollege();
        for (Map<String, Object> m : list) {
            try {
                String studentNo = (String) m.get("studentNo");
                Student s = studentMapper.selectOne(new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, studentNo));
                if (s == null) {
                    fail++;
                    failDetails.add("学号 " + studentNo + " 不存在");
                    continue;
                }
                if ("COUNSELOR".equals(currentRole) && StringUtils.hasText(userCollege) && !userCollege.equals(s.getCollege())) {
                    fail++;
                    failDetails.add("学号 " + studentNo + "(" + s.getName() + ") 不属于本学院(" + userCollege + ")，跳过");
                    continue;
                }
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
            } catch (org.springframework.dao.DuplicateKeyException e) {
                fail++;
                failDetails.add("学号 " + m.get("studentNo") + " 的课程 " + m.get("courseName") + " 已存在，跳过重复导入");
            } catch (Exception e) {
                fail++;
                failDetails.add("学号 " + m.get("studentNo") + " 的课程 " + m.get("courseName") + " 导入失败：" + e.getMessage());
            }
        }
        // 为成功导入成绩的学生自动生成"成绩单"材料
        Set<Long> gradeStudentIds = new HashSet<>();
        for (Map<String, Object> m : list) {
            try {
                String studentNo = (String) m.get("studentNo");
                Student s = studentMapper.selectOne(new LambdaQueryWrapper<Student>().eq(Student::getStudentNo, studentNo));
                if (s != null) gradeStudentIds.add(s.getId());
            } catch (Exception ignored) {}
        }
        for (Long sid : gradeStudentIds) {
            ArchiveMaterial existing = materialMapper.selectOne(new LambdaQueryWrapper<ArchiveMaterial>()
                    .eq(ArchiveMaterial::getStudentId, sid)
                    .eq(ArchiveMaterial::getMaterialType, AppConstants.MaterialType.GRADE_REPORT));
            if (existing == null) {
                ArchiveMaterial m = new ArchiveMaterial();
                m.setMaterialNo("MAT-GRADE-" + sid + "-" + System.currentTimeMillis());
                m.setStudentId(sid);
                m.setMaterialType(AppConstants.MaterialType.GRADE_REPORT);
                m.setFileName("成绩单");
                m.setFilePath("");
                m.setFileSize(0L);
                m.setUploadUserId(SecurityUtils.getCurrentUserId());
                m.setReviewStatus(AppConstants.ReviewStatus.PENDING);
                m.setPrecheckFlags("READABLE,FORMAT_MATCH,SIZE_VALID");
                materialMapper.insert(m);
            } else if (AppConstants.ReviewStatus.RETURNED.equals(existing.getReviewStatus())) {
                existing.setReviewStatus(AppConstants.ReviewStatus.PENDING);
                materialMapper.updateById(existing);
            }
        }

        systemLogService.record("IMPORT", "STUDENT", "导入成绩：成功 " + success + " 条，失败 " + fail + " 条");
        return Result.ok(Map.of("success", success, "fail", fail, "failDetails", failDetails));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Void> delete(@PathVariable Long id) {
        gradeMapper.deleteById(id);
        systemLogService.record("DELETE", "STUDENT", "删除成绩：ID=" + id);
        return Result.ok(null);
    }
}
