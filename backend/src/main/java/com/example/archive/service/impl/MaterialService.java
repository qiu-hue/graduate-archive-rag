package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.Student;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MaterialService {

    private final ArchiveMaterialMapper materialMapper;
    private final StudentMapper studentMapper;

    public Page<ArchiveMaterial> page(int page, int size, String materialType, String reviewStatus, String studentName) {
        LambdaQueryWrapper<ArchiveMaterial> w = new LambdaQueryWrapper<>();
        if (materialType != null) w.eq(ArchiveMaterial::getMaterialType, materialType);
        if (reviewStatus != null) w.eq(ArchiveMaterial::getReviewStatus, reviewStatus);
        w.orderByDesc(ArchiveMaterial::getCreatedAt);
        return materialMapper.selectPage(new Page<>(page, size), w);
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
        if (!"待审核".equals(m.getReviewStatus()) && !"已退回".equals(m.getReviewStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能删除待审核或已退回的材料");
        }
        materialMapper.deleteById(id);
    }

    @Transactional
    public void review(Long id, String action, String comment, Long reviewerId, String reviewerRole) {
        ArchiveMaterial m = getById(id);
        if (reviewerRole.equals("REVIEWER")) {
            // 初审
            if (!"待审核".equals(m.getReviewStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "只能审核待审核的材料");
            }
            if ("approve".equals(action)) {
                m.setReviewStatus("初审通过");
                m.setInitialReviewUserId(reviewerId);
                m.setInitialReviewTime(LocalDateTime.now());
            } else {
                m.setReviewStatus("已退回");
                m.setInitialReviewUserId(reviewerId);
                m.setInitialReviewComment(comment);
                m.setInitialReviewTime(LocalDateTime.now());
            }
        } else {
            // 终审
            if (!"初审通过".equals(m.getReviewStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "只能审核初审通过的材料");
            }
            if ("approve".equals(action)) {
                m.setReviewStatus("已归档");
                m.setFinalReviewUserId(reviewerId);
                m.setFinalReviewTime(LocalDateTime.now());
                checkArchiveStatus(m.getStudentId());
            } else {
                m.setReviewStatus("已退回");
                m.setFinalReviewUserId(reviewerId);
                m.setFinalReviewComment(comment);
                m.setFinalReviewTime(LocalDateTime.now());
            }
        }
        materialMapper.updateById(m);
    }

    @Transactional
    public void batchReview(List<Long> ids, String action, String comment, Long reviewerId, String role) {
        for (Long id : ids) {
            review(id, action, comment, reviewerId, role);
        }
    }

    private void checkArchiveStatus(Long studentId) {
        List<String> requiredTypes = List.of("GRADUATION_FORM", "PHYSICAL_EXAM", "INTERNSHIP_REPORT");
        for (String type : requiredTypes) {
            Long count = materialMapper.selectCount(new LambdaQueryWrapper<ArchiveMaterial>()
                    .eq(ArchiveMaterial::getStudentId, studentId)
                    .eq(ArchiveMaterial::getMaterialType, type)
                    .eq(ArchiveMaterial::getReviewStatus, "已归档"));
            if (count == 0) return;
        }
        Student student = studentMapper.selectById(studentId);
        student.setArchiveStatus("已归档");
        studentMapper.updateById(student);
    }
}
