package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.dto.response.MaterialVO;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.Student;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MaterialService {

    private final ArchiveMaterialMapper materialMapper;
    private final StudentMapper studentMapper;
    private final UserMapper userMapper;

    public Page<MaterialVO> page(int page, int size, String materialType, String reviewStatus, String studentName,
                                  String studentNo, String college, String sortField, String sortOrder) {
        LambdaQueryWrapper<ArchiveMaterial> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(materialType)) w.eq(ArchiveMaterial::getMaterialType, materialType);
        if (StringUtils.hasText(reviewStatus)) w.eq(ArchiveMaterial::getReviewStatus, reviewStatus);
        if (StringUtils.hasText(studentName)) {
            w.apply("student_id IN (SELECT id FROM students WHERE name LIKE {0})", "%" + studentName + "%");
        }
        if (StringUtils.hasText(studentNo)) {
            w.apply("student_id IN (SELECT id FROM students WHERE student_no LIKE {0})", "%" + studentNo + "%");
        }

        String currentRole = SecurityUtils.getCurrentRole();
        if (AppConstants.Role.COUNSELOR.equals(currentRole) || AppConstants.Role.REVIEWER.equals(currentRole)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) {
                w.apply("student_id IN (SELECT id FROM students WHERE college = {0})", userCollege);
            }
        } else if (StringUtils.hasText(college)) {
            w.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
        }

        applyMaterialSort(w, sortField, sortOrder);
        Page<ArchiveMaterial> raw = materialMapper.selectPage(new Page<>(page, size), w);
        return toVoPage(raw);
    }

    private void applyMaterialSort(LambdaQueryWrapper<ArchiveMaterial> w, String sortField, String sortOrder) {
        boolean asc = !"descending".equals(sortOrder);
        Set<String> safe = Set.of("materialNo", "reviewStatus", "createdAt", "uploadTime", "materialType", "fileSize");
        if (!StringUtils.hasText(sortField) || !safe.contains(sortField)) {
            w.last("ORDER BY created_at DESC");
            return;
        }
        String col = "uploadTime".equals(sortField) ? "created_at" : camelToSnake(sortField);
        w.last("ORDER BY " + col + (asc ? " ASC" : " DESC"));
    }

    private String camelToSnake(String s) {
        return s.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
    }

    public ArchiveMaterial getById(Long id) {
        ArchiveMaterial m = materialMapper.selectById(id);
        if (m == null) throw new BusinessException(ResultCode.NOT_FOUND, "材料不存在");
        return m;
    }

    public void create(ArchiveMaterial material) {
        materialMapper.insert(material);
    }

    public void delete(Long id) {
        ArchiveMaterial m = getById(id);
        if (!AppConstants.ReviewStatus.PENDING.equals(m.getReviewStatus())
                && !AppConstants.ReviewStatus.RETURNED.equals(m.getReviewStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能删除待审核或已退回的材料");
        }
        materialMapper.deleteById(id);
    }

    @Transactional
    public void review(Long id, String action, String comment, Long reviewerId, String reviewerRole) {
        ArchiveMaterial m = getById(id);
        boolean shouldCheckArchiveStatus = false;
        if (AppConstants.Role.REVIEWER.equals(reviewerRole)) {
            // 初审
            if (!AppConstants.ReviewStatus.PENDING.equals(m.getReviewStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "只能审核待审核的材料");
            }
            if ("approve".equals(action)) {
                m.setReviewStatus(AppConstants.ReviewStatus.INITIAL_PASSED);
                m.setInitialReviewUserId(reviewerId);
                m.setInitialReviewTime(LocalDateTime.now());
            } else {
                m.setReviewStatus(AppConstants.ReviewStatus.RETURNED);
                m.setInitialReviewUserId(reviewerId);
                m.setInitialReviewComment(comment);
                m.setInitialReviewTime(LocalDateTime.now());
            }
        } else {
            // 终审
            if (!AppConstants.ReviewStatus.INITIAL_PASSED.equals(m.getReviewStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "只能审核初审通过的材料");
            }
            if ("approve".equals(action)) {
                m.setReviewStatus(AppConstants.ReviewStatus.ARCHIVED);
                m.setFinalReviewUserId(reviewerId);
                m.setFinalReviewTime(LocalDateTime.now());
                shouldCheckArchiveStatus = true;
            } else {
                m.setReviewStatus(AppConstants.ReviewStatus.RETURNED);
                m.setFinalReviewUserId(reviewerId);
                m.setFinalReviewComment(comment);
                m.setFinalReviewTime(LocalDateTime.now());
            }
        }
        materialMapper.updateById(m);
        if (shouldCheckArchiveStatus) {
            checkArchiveStatus(m.getStudentId());
        }
    }

    @Transactional
    public void batchReview(List<Long> ids, String action, String comment, Long reviewerId, String role) {
        for (Long id : ids) {
            review(id, action, comment, reviewerId, role);
        }
    }

    private Page<MaterialVO> toVoPage(Page<ArchiveMaterial> raw) {
        Page<MaterialVO> voPage = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        if (raw.getRecords().isEmpty()) return voPage;

        Set<Long> studentIds = raw.getRecords().stream().map(ArchiveMaterial::getStudentId).collect(Collectors.toSet());
        Set<Long> userIds = raw.getRecords().stream().map(ArchiveMaterial::getUploadUserId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, Student> studentMap = studentMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(Student::getId, s -> s));
        Map<Long, String> userMap = userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(u -> u.getId(), u -> u.getRealName()));

        List<MaterialVO> vos = raw.getRecords().stream().map(m -> {
            MaterialVO vo = new MaterialVO();
            vo.setId(m.getId());
            vo.setMaterialNo(m.getMaterialNo());
            vo.setStudentId(m.getStudentId());
            Student s = studentMap.get(m.getStudentId());
            if (s != null) {
                vo.setStudentName(s.getName());
                vo.setStudentNoField(s.getStudentNo());
                vo.setCollege(s.getCollege());
            }
            vo.setMaterialType(m.getMaterialType());
            vo.setMaterialTypeLabel(AppConstants.MaterialType.LABELS.getOrDefault(m.getMaterialType(), m.getMaterialType()));
            vo.setFilePath(m.getFilePath());
            vo.setFileName(m.getFileName());
            vo.setFileSize(m.getFileSize());
            vo.setUploadUserId(m.getUploadUserId());
            vo.setUploadUserName(userMap.getOrDefault(m.getUploadUserId(), ""));
            vo.setReviewStatus(m.getReviewStatus());
            if (StringUtils.hasText(m.getPrecheckFlags())) {
                vo.setPrecheckFlags(Arrays.asList(m.getPrecheckFlags().split(",")));
            }
            vo.setInitialReviewComment(m.getInitialReviewComment());
            vo.setFinalReviewComment(m.getFinalReviewComment());
            if (m.getInitialReviewTime() != null) vo.setInitialReviewTime(m.getInitialReviewTime().toString().replace("T", " "));
            if (m.getFinalReviewTime() != null) vo.setFinalReviewTime(m.getFinalReviewTime().toString().replace("T", " "));
            vo.setUploadTime(m.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(vos);
        return voPage;
    }

    private void checkArchiveStatus(Long studentId) {
        for (String type : AppConstants.MaterialType.REQUIRED_ARCHIVE_TYPES) {
            Long count = materialMapper.selectCount(new LambdaQueryWrapper<ArchiveMaterial>()
                    .eq(ArchiveMaterial::getStudentId, studentId)
                    .eq(ArchiveMaterial::getMaterialType, type)
                    .eq(ArchiveMaterial::getReviewStatus, AppConstants.ReviewStatus.ARCHIVED));
            if (count == 0) return;
        }
        Student student = studentMapper.selectById(studentId);
        student.setArchiveStatus(AppConstants.ArchiveStatus.ARCHIVED);
        studentMapper.updateById(student);
    }
}
