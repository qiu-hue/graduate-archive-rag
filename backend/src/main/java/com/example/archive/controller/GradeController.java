package com.example.archive.controller;

import com.alibaba.excel.EasyExcel;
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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/grades")
@RequiredArgsConstructor
public class GradeController {

    private final GradeMapper gradeMapper;
    private final StudentMapper studentMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final SystemLogService systemLogService;
    private static final Path MATERIAL_DIR = Paths.get(System.getProperty("user.dir"), "upload-dir", "materials");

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
        Set<Long> gradeStudentIds = new HashSet<>();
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
                gradeStudentIds.add(s.getId());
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
        for (Long sid : gradeStudentIds) {
            Student student = studentMapper.selectById(sid);
            if (student == null) continue;
            Long gradeCount = gradeMapper.selectCount(new LambdaQueryWrapper<Grade>().eq(Grade::getStudentId, sid));
            if (gradeCount == null || gradeCount == 0) continue;
            ArchiveMaterial existing = materialMapper.selectOne(new LambdaQueryWrapper<ArchiveMaterial>()
                    .eq(ArchiveMaterial::getStudentId, sid)
                    .eq(ArchiveMaterial::getMaterialType, AppConstants.MaterialType.GRADE_REPORT));

            boolean isGeneratedReport = existing != null
                    && StringUtils.hasText(existing.getFileName())
                    && existing.getFileName().startsWith("成绩单_");
            boolean shouldGenerate = existing == null
                    || !StringUtils.hasText(existing.getFilePath())
                    || isGeneratedReport;

            if (!shouldGenerate) {
                if (AppConstants.ReviewStatus.RETURNED.equals(existing.getReviewStatus())) {
                    existing.setReviewStatus(AppConstants.ReviewStatus.PENDING);
                    materialMapper.updateById(existing);
                }
                continue;
            }

            try {
                Files.createDirectories(MATERIAL_DIR);
                String storedName = UUID.randomUUID() + ".xlsx";
                Path reportFile = MATERIAL_DIR.resolve(storedName);
                writeGradeReport(student, reportFile);

                if (existing == null) {
                    ArchiveMaterial material = new ArchiveMaterial();
                    material.setMaterialNo("MAT-GRADE-" + sid + "-" + System.currentTimeMillis());
                    material.setStudentId(sid);
                    material.setMaterialType(AppConstants.MaterialType.GRADE_REPORT);
                    material.setFileName("成绩单_" + student.getStudentNo() + ".xlsx");
                    material.setFilePath(storedName);
                    material.setFileSize(Files.size(reportFile));
                    material.setUploadUserId(SecurityUtils.getCurrentUserId());
                    material.setReviewStatus(AppConstants.ReviewStatus.PENDING);
                    material.setPrecheckFlags("READABLE,FORMAT_MATCH,SIZE_VALID");
                    materialMapper.insert(material);
                } else {
                    String oldPath = existing.getFilePath();
                    existing.setFileName("成绩单_" + student.getStudentNo() + ".xlsx");
                    existing.setFilePath(storedName);
                    existing.setFileSize(Files.size(reportFile));
                    existing.setUploadUserId(SecurityUtils.getCurrentUserId());
                    existing.setReviewStatus(AppConstants.ReviewStatus.PENDING);
                    existing.setPrecheckFlags("READABLE,FORMAT_MATCH,SIZE_VALID");
                    materialMapper.updateById(existing);
                    deleteStoredFile(oldPath, storedName);
                }
            } catch (IOException e) {
                failDetails.add("学号 " + student.getStudentNo() + " 的成绩单生成失败：" + e.getMessage());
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

    private void writeGradeReport(Student student, Path reportFile) throws IOException {
        List<Grade> grades = gradeMapper.selectList(new LambdaQueryWrapper<Grade>()
                .eq(Grade::getStudentId, student.getId())
                .orderByAsc(Grade::getAcademicYear)
                .orderByAsc(Grade::getTerm)
                .orderByAsc(Grade::getCourseName));

        List<List<String>> head = List.of(
                List.of("学号"),
                List.of("姓名"),
                List.of("学院"),
                List.of("专业"),
                List.of("学年"),
                List.of("学期"),
                List.of("课程代码"),
                List.of("课程名称"),
                List.of("课程性质"),
                List.of("考试类型"),
                List.of("学分"),
                List.of("成绩")
        );
        List<List<Object>> rows = new ArrayList<>();
        for (Grade grade : grades) {
            List<Object> row = new ArrayList<>();
            row.add(value(student.getStudentNo()));
            row.add(value(student.getName()));
            row.add(value(student.getCollege()));
            row.add(value(student.getMajor()));
            row.add(value(grade.getAcademicYear()));
            row.add(value(grade.getSemester()));
            row.add(value(grade.getCourseCode()));
            row.add(value(grade.getCourseName()));
            row.add(value(grade.getCourseNature()));
            row.add(value(grade.getExamType()));
            row.add(grade.getCredit() == null ? "" : grade.getCredit());
            row.add(value(grade.getScore()));
            rows.add(row);
        }
        EasyExcel.write(reportFile.toFile()).head(head).sheet("成绩单").doWrite(rows);
    }

    private String value(String text) {
        return text == null ? "" : text;
    }

    private void deleteStoredFile(String storedName, String replacementName) {
        if (!StringUtils.hasText(storedName) || storedName.equals(replacementName)) return;
        try {
            Path target = MATERIAL_DIR.resolve(storedName).normalize();
            if (target.startsWith(MATERIAL_DIR.normalize())) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // 新成绩单已保存，旧文件清理失败不影响导入结果。
        }
    }
}
