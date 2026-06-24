package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.entity.Student;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.TransferRecordMapper;
import com.example.archive.mapper.GradeMapper;
import com.example.archive.entity.User;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.RoleMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentMapper studentMapper;
    private final GradeMapper gradeMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final TransferRecordMapper transferMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;

    public Page<Student> page(int page, int size, String name, String studentNo, String college, String status,
                              String sortField, String sortOrder) {
        LambdaQueryWrapper<Student> w = new LambdaQueryWrapper<>();
        w.ne(Student::getStatus, AppConstants.StudentStatus.DELETED);
        if (StringUtils.hasText(name)) w.like(Student::getName, name);
        if (StringUtils.hasText(studentNo)) w.like(Student::getStudentNo, studentNo);
        if (StringUtils.hasText(status)) w.eq(Student::getStatus, status);

        String currentRole = SecurityUtils.getCurrentRole();
        if (AppConstants.Role.COUNSELOR.equals(currentRole) || AppConstants.Role.REVIEWER.equals(currentRole)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) w.eq(Student::getCollege, userCollege);
        } else if (StringUtils.hasText(college)) {
            w.eq(Student::getCollege, college);
        }

        applyStudentSort(w, sortField, sortOrder);
        return studentMapper.selectPage(new Page<>(page, size), w);
    }

    private void applyStudentSort(LambdaQueryWrapper<Student> w, String sortField, String sortOrder) {
        boolean asc = !"descending".equals(sortOrder);
        Set<String> safe = Set.of("studentNo", "name", "college", "major", "archiveStatus", "status", "enrollmentYear");
        if (StringUtils.hasText(sortField) && safe.contains(sortField)) {
            w.last("ORDER BY " + camelToSnake(sortField) + (asc ? " ASC" : " DESC"));
        } else {
            w.last("ORDER BY created_at DESC");
        }
    }

    private String camelToSnake(String s) {
        return s.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
    }

    public Student getById(Long id) {
        Student s = studentMapper.selectById(id);
        if (s == null) throw new BusinessException(ResultCode.NOT_FOUND, "学生不存在");
        String currentRole = SecurityUtils.getCurrentRole();
        if ((AppConstants.Role.COUNSELOR.equals(currentRole) || AppConstants.Role.REVIEWER.equals(currentRole))
                && StringUtils.hasText(SecurityUtils.getCurrentCollege())
                && !SecurityUtils.getCurrentCollege().equals(s.getCollege())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看非本学院学生");
        }
        if (AppConstants.Role.STUDENT.equals(currentRole)
                && SecurityUtils.getCurrentStudentId() != null
                && !SecurityUtils.getCurrentStudentId().equals(id)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权查看其他学生");
        }
        return s;
    }

    public Map<String, Object> getDetail(Long id) {
        Student s = getById(id);
        Map<String, Object> detail = new LinkedHashMap<>();
        detail.put("id", s.getId());
        detail.put("studentNo", s.getStudentNo());
        detail.put("name", s.getName());
        detail.put("gender", s.getGender());
        detail.put("college", s.getCollege());
        detail.put("major", s.getMajor());
        detail.put("className", s.getClassName());
        detail.put("enrollmentYear", s.getEnrollmentYear());
        detail.put("graduationYear", s.getGraduationYear());
        detail.put("phone", s.getPhone());
        detail.put("email", s.getEmail());
        detail.put("status", s.getStatus());
        detail.put("createdAt", s.getCreatedAt());
        detail.put("updatedAt", s.getUpdatedAt());
        Map<String, Object> progress = getArchiveProgress(id);
        detail.put("archiveStatus", progress.get("computedArchiveStatus"));
        detail.putAll(progress);
        return detail;
    }

    public Map<String, Object> getArchiveProgress(Long studentId) {
        List<ArchiveMaterial> materials = materialMapper.selectList(new LambdaQueryWrapper<ArchiveMaterial>()
                .eq(ArchiveMaterial::getStudentId, studentId)
                .in(ArchiveMaterial::getMaterialType, AppConstants.MaterialType.REQUIRED_ARCHIVE_TYPES)
                .orderByDesc(ArchiveMaterial::getCreatedAt));
        Map<String, ArchiveMaterial> latestByType = new HashMap<>();
        for (ArchiveMaterial material : materials) {
            latestByType.putIfAbsent(material.getMaterialType(), material);
        }

        List<Map<String, Object>> archiveItems = new ArrayList<>();
        List<String> missingMaterials = new ArrayList<>();
        int archivedCount = 0;
        for (String type : List.of(
                AppConstants.MaterialType.GRADUATION_FORM,
                AppConstants.MaterialType.PHYSICAL_EXAM,
                AppConstants.MaterialType.INTERNSHIP_REPORT)) {
            ArchiveMaterial material = latestByType.get(type);
            boolean archived = material != null && AppConstants.ReviewStatus.ARCHIVED.equals(material.getReviewStatus());
            if (archived) {
                archivedCount++;
            } else {
                missingMaterials.add(AppConstants.MaterialType.LABELS.get(type));
            }

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("materialType", type);
            item.put("name", AppConstants.MaterialType.LABELS.get(type));
            item.put("done", archived);
            item.put("status", material != null ? material.getReviewStatus() : "未上传");
            item.put("date", material != null && material.getCreatedAt() != null ? material.getCreatedAt().toLocalDate().toString() : "");
            item.put("materialNo", material != null ? material.getMaterialNo() : "");
            archiveItems.add(item);
        }

        int requiredCount = AppConstants.MaterialType.REQUIRED_ARCHIVE_TYPES.size();
        Map<String, Object> progress = new LinkedHashMap<>();
        progress.put("archiveItems", archiveItems);
        progress.put("archivedMaterialCount", archivedCount);
        progress.put("totalRequiredMaterials", requiredCount);
        progress.put("archiveCompleteness", archivedCount + "/" + requiredCount);
        progress.put("archiveCompletenessRate", requiredCount == 0 ? 0 : archivedCount * 100 / requiredCount);
        progress.put("missingMaterials", missingMaterials);
        progress.put("computedArchiveStatus", archivedCount == requiredCount
                ? AppConstants.ArchiveStatus.ARCHIVED
                : AppConstants.ArchiveStatus.NOT_ARCHIVED);
        progress.put("archiveMaterials", buildArchiveMaterials(studentId));
        return progress;
    }

    private List<Map<String, Object>> buildArchiveMaterials(Long studentId) {
        List<ArchiveMaterial> materials = materialMapper.selectList(new LambdaQueryWrapper<ArchiveMaterial>()
                .eq(ArchiveMaterial::getStudentId, studentId)
                .orderByDesc(ArchiveMaterial::getCreatedAt));

        List<Map<String, Object>> rows = new ArrayList<>();
        for (ArchiveMaterial material : materials) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", material.getId());
            row.put("materialNo", material.getMaterialNo());
            row.put("materialType", material.getMaterialType());
            row.put("materialTypeLabel", AppConstants.MaterialType.LABELS.getOrDefault(material.getMaterialType(), material.getMaterialType()));
            row.put("fileName", material.getFileName());
            row.put("fileSize", material.getFileSize());
            row.put("reviewStatus", material.getReviewStatus());
            row.put("uploadTime", material.getCreatedAt() != null ? material.getCreatedAt().toString().replace("T", " ") : "");
            row.put("initialReviewComment", material.getInitialReviewComment());
            row.put("finalReviewComment", material.getFinalReviewComment());
            rows.add(row);
        }
        return rows;
    }

    public Map<String, Object> lookupByStudentNos(List<String> studentNos) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (studentNos == null || studentNos.isEmpty()) return result;
        LambdaQueryWrapper<Student> w = new LambdaQueryWrapper<Student>()
                .in(Student::getStudentNo, studentNos);
        String currentRole = SecurityUtils.getCurrentRole();
        if (AppConstants.Role.COUNSELOR.equals(currentRole) || AppConstants.Role.REVIEWER.equals(currentRole)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) w.eq(Student::getCollege, userCollege);
        }
        List<Student> students = studentMapper.selectList(w);
        Map<String, Object> map = new LinkedHashMap<>();
        for (Student s : students) {
            Map<String, Object> info = new LinkedHashMap<>();
            info.put("id", s.getId());
            info.put("college", s.getCollege());
            info.put("name", s.getName());
            map.put(s.getStudentNo(), info);
        }
        result.put("students", map);
        result.put("totalFound", students.size());
        result.put("totalRequested", studentNos.size());
        return result;
    }

    public void create(Student student) {
        studentMapper.insert(student);
        // 自动创建学生登录账号
        User user = new User();
        user.setUsername(student.getStudentNo());
        user.setPassword(passwordEncoder.encode("1"));
        user.setRealName(student.getName());
        user.setRoleId(5L); // STUDENT 角色 ID
        user.setCollege(student.getCollege());
        user.setStudentId(student.getId());
        user.setMustChangePassword(false);
        user.setStatus(AppConstants.UserStatus.NORMAL);
        userMapper.insert(user);
    }

    public void delete(Long id) {
        Student s = getById(id);
        boolean hasGrades = gradeMapper.selectCount(new LambdaQueryWrapper<com.example.archive.entity.Grade>().eq(com.example.archive.entity.Grade::getStudentId, id)) > 0;
        boolean hasMaterials = materialMapper.selectCount(new LambdaQueryWrapper<com.example.archive.entity.ArchiveMaterial>().eq(com.example.archive.entity.ArchiveMaterial::getStudentId, id)) > 0;
        boolean hasTransfers = transferMapper.selectCount(new LambdaQueryWrapper<com.example.archive.entity.TransferRecord>().eq(com.example.archive.entity.TransferRecord::getStudentId, id)) > 0;

        if (hasGrades || hasMaterials || hasTransfers) {
            s.setStatus(AppConstants.StudentStatus.GRADUATED);
        } else {
            s.setStatus(AppConstants.StudentStatus.DELETED);
        }
        studentMapper.updateById(s);
    }
}
