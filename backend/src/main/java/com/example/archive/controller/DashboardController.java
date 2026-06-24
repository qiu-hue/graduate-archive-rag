package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.archive.common.AppConstants;
import com.example.archive.common.Result;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.Student;
import com.example.archive.entity.TransferRecord;
import com.example.archive.entity.User;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.TransferRecordMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.SecurityUtils;
import com.example.archive.service.impl.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final StudentMapper studentMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final TransferRecordMapper transferMapper;
    private final UserMapper userMapper;
    private final StudentService studentService;

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        String role = SecurityUtils.getCurrentRole();
        Map<String, Object> data = new LinkedHashMap<>();

        switch (role) {
            case AppConstants.Role.ADMIN -> {
                data.put("studentTotal", studentMapper.selectCount(
                        new LambdaQueryWrapper<Student>().ne(Student::getStatus, AppConstants.StudentStatus.DELETED)));
                data.put("archivedCount", studentMapper.selectCount(
                        new LambdaQueryWrapper<Student>()
                                .eq(Student::getArchiveStatus, AppConstants.ArchiveStatus.ARCHIVED)
                                .ne(Student::getStatus, AppConstants.StudentStatus.DELETED)));
                data.put("userCount", userMapper.selectCount(
                        new LambdaQueryWrapper<User>().ne(User::getStatus, AppConstants.UserStatus.DISABLED)));
                data.put("collegeCount", studentMapper.selectList(
                                new LambdaQueryWrapper<Student>().ne(Student::getStatus, AppConstants.StudentStatus.DELETED))
                        .stream()
                        .map(Student::getCollege)
                        .filter(StringUtils::hasText)
                        .distinct()
                        .count());
            }
            case AppConstants.Role.COUNSELOR -> {
                String college = SecurityUtils.getCurrentCollege();
                LambdaQueryWrapper<Student> collegeFilter = new LambdaQueryWrapper<Student>()
                        .ne(Student::getStatus, AppConstants.StudentStatus.DELETED);
                if (StringUtils.hasText(college)) collegeFilter.eq(Student::getCollege, college);
                data.put("collegeStudentTotal", studentMapper.selectCount(collegeFilter));

                Long userId = SecurityUtils.getCurrentUserId();
                data.put("uploadedMaterialCount", materialMapper.selectCount(
                        new LambdaQueryWrapper<ArchiveMaterial>().eq(ArchiveMaterial::getUploadUserId, userId)));

                LambdaQueryWrapper<ArchiveMaterial> pendingFilter = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, AppConstants.ReviewStatus.PENDING);
                if (StringUtils.hasText(college)) pendingFilter.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                data.put("pendingMaterial", materialMapper.selectCount(pendingFilter));

                LambdaQueryWrapper<ArchiveMaterial> returnedFilter = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, AppConstants.ReviewStatus.RETURNED);
                if (StringUtils.hasText(college)) returnedFilter.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                data.put("returnedMaterial", materialMapper.selectCount(returnedFilter));
            }
            case AppConstants.Role.REVIEWER -> {
                String college = SecurityUtils.getCurrentCollege();
                LambdaQueryWrapper<ArchiveMaterial> pendingReview = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, AppConstants.ReviewStatus.PENDING);
                if (StringUtils.hasText(college)) pendingReview.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                data.put("pendingInitialReview", materialMapper.selectCount(pendingReview));

                LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
                LambdaQueryWrapper<ArchiveMaterial> approvedMonth = new LambdaQueryWrapper<ArchiveMaterial>()
                        .ge(ArchiveMaterial::getInitialReviewTime, monthStart)
                        .in(ArchiveMaterial::getReviewStatus, AppConstants.ReviewStatus.INITIAL_PASSED, AppConstants.ReviewStatus.ARCHIVED);
                if (StringUtils.hasText(college)) approvedMonth.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                data.put("approvedThisMonth", materialMapper.selectCount(approvedMonth));

                LambdaQueryWrapper<ArchiveMaterial> returnedMonth = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, AppConstants.ReviewStatus.RETURNED)
                        .ge(ArchiveMaterial::getInitialReviewTime, monthStart);
                if (StringUtils.hasText(college)) returnedMonth.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                data.put("returnedThisMonth", materialMapper.selectCount(returnedMonth));

                LambdaQueryWrapper<Student> collegeFilter = new LambdaQueryWrapper<Student>()
                        .ne(Student::getStatus, AppConstants.StudentStatus.DELETED);
                if (StringUtils.hasText(college)) collegeFilter.eq(Student::getCollege, college);
                data.put("collegeStudentTotal", studentMapper.selectCount(collegeFilter));
            }
            case AppConstants.Role.ARCHIVIST -> {
                data.put("pendingFinalReview", materialMapper.selectCount(
                        new LambdaQueryWrapper<ArchiveMaterial>().eq(ArchiveMaterial::getReviewStatus, AppConstants.ReviewStatus.INITIAL_PASSED)));
                data.put("pendingTransfer", transferMapper.selectCount(
                        new LambdaQueryWrapper<TransferRecord>().eq(TransferRecord::getStatus, AppConstants.TransferStatus.PENDING)));
                data.put("organizingCount", transferMapper.selectCount(
                        new LambdaQueryWrapper<TransferRecord>().eq(TransferRecord::getStatus, AppConstants.TransferStatus.ORGANIZING)));
                LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
                data.put("shippedThisMonth", transferMapper.selectCount(
                        new LambdaQueryWrapper<TransferRecord>()
                                .and(w -> w.eq(TransferRecord::getStatus, AppConstants.TransferStatus.SHIPPED)
                                        .or()
                                        .eq(TransferRecord::getStatus, AppConstants.TransferStatus.RECEIVED))
                                .ge(TransferRecord::getShipDate, monthStart)));
            }
            case AppConstants.Role.STUDENT -> {
                Long studentId = SecurityUtils.getCurrentStudentId();
                Student s = studentMapper.selectById(studentId);
                data.put("myArchiveStatus", s != null ? s.getArchiveStatus() : "未知");
                data.put("studentName", s != null ? s.getName() : "");
                data.put("studentNo", s != null ? s.getStudentNo() : "");
                data.put("college", s != null ? s.getCollege() : "");
                data.put("major", s != null ? s.getMajor() : "");
                data.put("className", s != null ? s.getClassName() : "");
                data.putAll(studentService.getArchiveProgress(studentId));
                TransferRecord latestTransfer = transferMapper.selectOne(
                        new LambdaQueryWrapper<TransferRecord>()
                                .eq(TransferRecord::getStudentId, studentId)
                                .orderByDesc(TransferRecord::getCreatedAt)
                                .last("LIMIT 1"));
                data.put("myTransferStatus", latestTransfer != null ? latestTransfer.getStatus() : "无");
            }
        }

        return Result.ok(data);
    }

    @GetMapping("/todos")
    public Result<List<Map<String, Object>>> todos() {
        String role = SecurityUtils.getCurrentRole();
        List<Map<String, Object>> todos = new ArrayList<>();

        switch (role) {
            case AppConstants.Role.ADMIN -> {
                // 管理员只负责基础数据和系统维护，不承接材料审核、调档流转等业务待办。
            }
            case AppConstants.Role.COUNSELOR -> {
                String college = SecurityUtils.getCurrentCollege();
                addMaterialTodos(todos, AppConstants.ReviewStatus.RETURNED, college, "材料被退回", "danger", "/materials", 5);
                addMissingMaterialTodos(todos, college, 5);
            }
            case AppConstants.Role.REVIEWER -> addMaterialTodos(todos, AppConstants.ReviewStatus.PENDING, SecurityUtils.getCurrentCollege(), "待初审材料", "warning", "/materials/review", 8);
            case AppConstants.Role.ARCHIVIST -> {
                addMaterialTodos(todos, AppConstants.ReviewStatus.INITIAL_PASSED, null, "待终审材料", "warning", "/materials/review", 4);
                addTransferTodos(todos, AppConstants.TransferStatus.PENDING, "调档待审核", "warning", "/transfer", 3);
                addTransferTodos(todos, AppConstants.TransferStatus.ORGANIZING, "档案整理中", "primary", "/transfer", 3);
            }
            case AppConstants.Role.STUDENT -> {
                Long studentId = SecurityUtils.getCurrentStudentId();
                Map<String, Object> progress = studentService.getArchiveProgress(studentId);
                @SuppressWarnings("unchecked")
                List<String> missingMaterials = (List<String>) progress.getOrDefault("missingMaterials", Collections.emptyList());
                for (String material : missingMaterials) {
                    todos.add(todo("缺失必需材料", material + " 尚未归档", "danger", "/search"));
                }
                TransferRecord latestTransfer = transferMapper.selectOne(new LambdaQueryWrapper<TransferRecord>()
                        .eq(TransferRecord::getStudentId, studentId)
                        .orderByDesc(TransferRecord::getCreatedAt)
                        .last("LIMIT 1"));
                if (latestTransfer != null && !AppConstants.TransferStatus.RECEIVED.equals(latestTransfer.getStatus())) {
                    todos.add(todo("调档进度", latestTransfer.getTransferNo() + " 当前为 " + latestTransfer.getStatus(), "primary", "/transfer"));
                }
            }
        }

        return Result.ok(todos);
    }

    @GetMapping("/analytics")
    public Result<Map<String, Object>> analytics() {
        String role = SecurityUtils.getCurrentRole();
        Map<String, Object> data = new LinkedHashMap<>();

        switch (role) {
            case AppConstants.Role.ADMIN -> {
                data.put("archiveStatus", archiveStatusItems(null));
                data.put("collegeArchiveRates", collegeArchiveRates(null));
            }
            case AppConstants.Role.COUNSELOR -> {
                String college = SecurityUtils.getCurrentCollege();
                data.put("archiveStatus", archiveStatusItems(college));
                data.put("materialStatus", materialStatusItems(college));
            }
            case AppConstants.Role.REVIEWER -> {
                String college = SecurityUtils.getCurrentCollege();
                data.put("materialStatus", materialStatusItems(college));
                data.put("archiveStatus", archiveStatusItems(college));
            }
            case AppConstants.Role.ARCHIVIST -> {
                data.put("materialStatus", materialStatusItems(null));
                data.put("transferStatus", transferStatusItems());
            }
            case AppConstants.Role.STUDENT -> {
                Long studentId = SecurityUtils.getCurrentStudentId();
                data.put("myTransferStatus", studentTransferStatusItems(studentId));
            }
        }
        return Result.ok(data);
    }

    private List<Map<String, Object>> archiveStatusItems(String college) {
        return List.of(
                chartItem("已归档", countStudentsByArchiveStatus(AppConstants.ArchiveStatus.ARCHIVED, college)),
                chartItem("未归档", countStudentsByArchiveStatus(AppConstants.ArchiveStatus.NOT_ARCHIVED, college))
        );
    }

    private List<Map<String, Object>> materialStatusItems(String college) {
        return List.of(
                chartItem(AppConstants.ReviewStatus.PENDING, countMaterialsByStatus(AppConstants.ReviewStatus.PENDING, college)),
                chartItem(AppConstants.ReviewStatus.INITIAL_PASSED, countMaterialsByStatus(AppConstants.ReviewStatus.INITIAL_PASSED, college)),
                chartItem(AppConstants.ReviewStatus.RETURNED, countMaterialsByStatus(AppConstants.ReviewStatus.RETURNED, college)),
                chartItem(AppConstants.ReviewStatus.ARCHIVED, countMaterialsByStatus(AppConstants.ReviewStatus.ARCHIVED, college))
        );
    }

    private List<Map<String, Object>> transferStatusItems() {
        return List.of(
                chartItem(AppConstants.TransferStatus.PENDING, countTransfersByStatus(AppConstants.TransferStatus.PENDING)),
                chartItem(AppConstants.TransferStatus.APPROVED, countTransfersByStatus(AppConstants.TransferStatus.APPROVED)),
                chartItem(AppConstants.TransferStatus.ORGANIZING, countTransfersByStatus(AppConstants.TransferStatus.ORGANIZING)),
                chartItem(AppConstants.TransferStatus.SHIPPED, countTransfersByStatus(AppConstants.TransferStatus.SHIPPED)),
                chartItem(AppConstants.TransferStatus.RECEIVED, countTransfersByStatus(AppConstants.TransferStatus.RECEIVED))
        );
    }

    private List<Map<String, Object>> studentTransferStatusItems(Long studentId) {
        if (studentId == null || studentId <= 0) return Collections.emptyList();
        return List.of(
                chartItem(AppConstants.TransferStatus.PENDING, countStudentTransfersByStatus(studentId, AppConstants.TransferStatus.PENDING)),
                chartItem(AppConstants.TransferStatus.APPROVED, countStudentTransfersByStatus(studentId, AppConstants.TransferStatus.APPROVED)),
                chartItem(AppConstants.TransferStatus.ORGANIZING, countStudentTransfersByStatus(studentId, AppConstants.TransferStatus.ORGANIZING)),
                chartItem(AppConstants.TransferStatus.SHIPPED, countStudentTransfersByStatus(studentId, AppConstants.TransferStatus.SHIPPED)),
                chartItem(AppConstants.TransferStatus.RECEIVED, countStudentTransfersByStatus(studentId, AppConstants.TransferStatus.RECEIVED))
        );
    }

    private Long countStudentsByArchiveStatus(String status, String college) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .eq(Student::getArchiveStatus, status)
                .ne(Student::getStatus, AppConstants.StudentStatus.DELETED);
        if (StringUtils.hasText(college)) wrapper.eq(Student::getCollege, college);
        return studentMapper.selectCount(wrapper);
    }

    private Long countMaterialsByStatus(String status, String college) {
        LambdaQueryWrapper<ArchiveMaterial> wrapper = new LambdaQueryWrapper<ArchiveMaterial>().eq(ArchiveMaterial::getReviewStatus, status);
        if (StringUtils.hasText(college)) {
            wrapper.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
        }
        return materialMapper.selectCount(wrapper);
    }

    private Long countTransfersByStatus(String status) {
        return transferMapper.selectCount(new LambdaQueryWrapper<TransferRecord>().eq(TransferRecord::getStatus, status));
    }

    private Long countStudentTransfersByStatus(Long studentId, String status) {
        return transferMapper.selectCount(new LambdaQueryWrapper<TransferRecord>()
                .eq(TransferRecord::getStudentId, studentId)
                .eq(TransferRecord::getStatus, status));
    }

    private List<Map<String, Object>> collegeArchiveRates(String college) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .ne(Student::getStatus, AppConstants.StudentStatus.DELETED);
        if (StringUtils.hasText(college)) wrapper.eq(Student::getCollege, college);
        List<Student> students = studentMapper.selectList(wrapper);
        Map<String, List<Student>> byCollege = students.stream()
                .filter(s -> StringUtils.hasText(s.getCollege()))
                .collect(Collectors.groupingBy(Student::getCollege, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map.Entry<String, List<Student>> entry : byCollege.entrySet()) {
            long total = entry.getValue().size();
            long archived = entry.getValue().stream().filter(s -> AppConstants.ArchiveStatus.ARCHIVED.equals(s.getArchiveStatus())).count();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("name", entry.getKey());
            row.put("total", total);
            row.put("archived", archived);
            row.put("rate", total == 0 ? 0 : Math.round(archived * 100.0 / total));
            rows.add(row);
        }
        return rows;
    }

    private Map<String, Object> chartItem(String name, Number value) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("name", name);
        item.put("value", value);
        return item;
    }

    private void addMaterialTodos(List<Map<String, Object>> todos, String status, String college, String title, String type, String path, int limit) {
        LambdaQueryWrapper<ArchiveMaterial> wrapper = new LambdaQueryWrapper<ArchiveMaterial>()
                .eq(ArchiveMaterial::getReviewStatus, status)
                .orderByDesc(ArchiveMaterial::getCreatedAt)
                .last("LIMIT " + limit);
        if (StringUtils.hasText(college)) wrapper.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
        List<ArchiveMaterial> materials = materialMapper.selectList(wrapper);
        Map<Long, Student> students = studentMap(materials.stream().map(ArchiveMaterial::getStudentId).collect(Collectors.toSet()));
        for (ArchiveMaterial material : materials) {
            Student student = students.get(material.getStudentId());
            String studentName = student != null ? student.getName() : "未知学生";
            String label = AppConstants.MaterialType.LABELS.getOrDefault(material.getMaterialType(), material.getMaterialType());
            todos.add(todo(title, studentName + " 的 " + label + "：" + status, type, path));
        }
    }

    private void addTransferTodos(List<Map<String, Object>> todos, String status, String title, String type, String path, int limit) {
        List<TransferRecord> transfers = transferMapper.selectList(new LambdaQueryWrapper<TransferRecord>()
                .eq(TransferRecord::getStatus, status)
                .orderByDesc(TransferRecord::getCreatedAt)
                .last("LIMIT " + limit));
        Map<Long, Student> students = studentMap(transfers.stream().map(TransferRecord::getStudentId).collect(Collectors.toSet()));
        for (TransferRecord transfer : transfers) {
            Student student = students.get(transfer.getStudentId());
            String studentName = student != null ? student.getName() : "未知学生";
            todos.add(todo(title, studentName + " · " + transfer.getTransferNo() + " · " + status, type, path));
        }
    }

    private void addMissingMaterialTodos(List<Map<String, Object>> todos, String college, int limit) {
        LambdaQueryWrapper<Student> wrapper = new LambdaQueryWrapper<Student>()
                .ne(Student::getStatus, AppConstants.StudentStatus.DELETED)
                .orderByDesc(Student::getCreatedAt);
        if (StringUtils.hasText(college)) wrapper.eq(Student::getCollege, college);
        List<Student> students = studentMapper.selectList(wrapper);
        for (Student student : students) {
            if (todos.size() >= limit) return;
            Map<String, Object> progress = studentService.getArchiveProgress(student.getId());
            @SuppressWarnings("unchecked")
            List<String> missing = (List<String>) progress.getOrDefault("missingMaterials", Collections.emptyList());
            if (!missing.isEmpty()) {
                todos.add(todo("必需材料缺失", student.getName() + " 缺失：" + String.join("、", missing), "danger", "/students/" + student.getId()));
            }
        }
    }

    private Map<Long, Student> studentMap(Set<Long> studentIds) {
        Set<Long> ids = studentIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) return new HashMap<>();
        return studentMapper.selectBatchIds(ids).stream().collect(Collectors.toMap(Student::getId, s -> s));
    }

    private Map<String, Object> todo(String title, String description, String type, String path) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("title", title);
        item.put("description", description);
        item.put("type", type);
        item.put("path", path);
        return item;
    }
}
