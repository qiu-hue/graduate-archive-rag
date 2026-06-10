package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.archive.common.Result;
import com.example.archive.entity.Student;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.TransferRecord;
import com.example.archive.entity.User;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.TransferRecordMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final StudentMapper studentMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final TransferRecordMapper transferMapper;
    private final UserMapper userMapper;

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary() {
        String role = SecurityUtils.getCurrentRole();
        Map<String, Object> data = new LinkedHashMap<>();

        switch (role) {
            case "ADMIN" -> {
                data.put("studentTotal", studentMapper.selectCount(
                        new LambdaQueryWrapper<Student>().ne(Student::getStatus, "已删除")));
                data.put("archivedCount", studentMapper.selectCount(
                        new LambdaQueryWrapper<Student>().eq(Student::getArchiveStatus, "已归档").ne(Student::getStatus, "已删除")));
                data.put("userCount", userMapper.selectCount(
                        new LambdaQueryWrapper<User>().ne(User::getStatus, "禁用")));
                data.put("pendingTransfer", transferMapper.selectCount(
                        new LambdaQueryWrapper<TransferRecord>().eq(TransferRecord::getStatus, "待审核")));
            }
            case "COUNSELOR" -> {
                String college = SecurityUtils.getCurrentCollege();
                LambdaQueryWrapper<Student> collegeFilter = new LambdaQueryWrapper<Student>()
                        .ne(Student::getStatus, "已删除");
                if (StringUtils.hasText(college)) collegeFilter.eq(Student::getCollege, college);
                data.put("collegeStudentTotal", studentMapper.selectCount(collegeFilter));

                Long userId = SecurityUtils.getCurrentUserId();
                data.put("uploadedMaterialCount", materialMapper.selectCount(
                        new LambdaQueryWrapper<ArchiveMaterial>().eq(ArchiveMaterial::getUploadUserId, userId)));

                LambdaQueryWrapper<ArchiveMaterial> pendingFilter = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, "待审核");
                if (StringUtils.hasText(college)) {
                    pendingFilter.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                }
                data.put("pendingMaterial", materialMapper.selectCount(pendingFilter));

                LambdaQueryWrapper<ArchiveMaterial> returnedFilter = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, "已退回");
                if (StringUtils.hasText(college)) {
                    returnedFilter.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                }
                data.put("returnedMaterial", materialMapper.selectCount(returnedFilter));
            }
            case "REVIEWER" -> {
                String college = SecurityUtils.getCurrentCollege();
                LambdaQueryWrapper<ArchiveMaterial> pendingReview = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, "待审核");
                if (StringUtils.hasText(college)) {
                    pendingReview.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                }
                data.put("pendingInitialReview", materialMapper.selectCount(pendingReview));

                LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
                LambdaQueryWrapper<ArchiveMaterial> approvedMonth = new LambdaQueryWrapper<ArchiveMaterial>()
                        .ge(ArchiveMaterial::getInitialReviewTime, monthStart)
                        .in(ArchiveMaterial::getReviewStatus, "初审通过", "已归档");
                if (StringUtils.hasText(college)) {
                    approvedMonth.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                }
                data.put("approvedThisMonth", materialMapper.selectCount(approvedMonth));

                LambdaQueryWrapper<ArchiveMaterial> returnedMonth = new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getReviewStatus, "已退回")
                        .ge(ArchiveMaterial::getInitialReviewTime, monthStart);
                if (StringUtils.hasText(college)) {
                    returnedMonth.apply("student_id IN (SELECT id FROM students WHERE college = {0})", college);
                }
                data.put("returnedThisMonth", materialMapper.selectCount(returnedMonth));

                LambdaQueryWrapper<Student> collegeFilter = new LambdaQueryWrapper<Student>()
                        .ne(Student::getStatus, "已删除");
                if (StringUtils.hasText(college)) collegeFilter.eq(Student::getCollege, college);
                data.put("collegeStudentTotal", studentMapper.selectCount(collegeFilter));
            }
            case "ARCHIVIST" -> {
                data.put("pendingFinalReview", materialMapper.selectCount(
                        new LambdaQueryWrapper<ArchiveMaterial>().eq(ArchiveMaterial::getReviewStatus, "初审通过")));
                data.put("pendingTransfer", transferMapper.selectCount(
                        new LambdaQueryWrapper<TransferRecord>().eq(TransferRecord::getStatus, "待审核")));
                data.put("organizingCount", transferMapper.selectCount(
                        new LambdaQueryWrapper<TransferRecord>().eq(TransferRecord::getStatus, "整理中")));
                LocalDateTime monthStart = LocalDateTime.now().withDayOfMonth(1).withHour(0).withMinute(0).withSecond(0);
                data.put("shippedThisMonth", transferMapper.selectCount(
                        new LambdaQueryWrapper<TransferRecord>()
                                .and(w -> w.eq(TransferRecord::getStatus, "已寄出").or().eq(TransferRecord::getStatus, "已签收"))
                                .ge(TransferRecord::getShipDate, monthStart)));
            }
            case "STUDENT" -> {
                Long studentId = SecurityUtils.getCurrentStudentId();
                Student s = studentMapper.selectById(studentId);
                data.put("myArchiveStatus", s != null ? s.getArchiveStatus() : "未知");
                data.put("studentName", s != null ? s.getName() : "");
                data.put("studentNo", s != null ? s.getStudentNo() : "");
                data.put("college", s != null ? s.getCollege() : "");
                data.put("major", s != null ? s.getMajor() : "");
                data.put("className", s != null ? s.getClassName() : "");
                long archivedMaterialCount = materialMapper.selectCount(
                        new LambdaQueryWrapper<ArchiveMaterial>()
                                .eq(ArchiveMaterial::getStudentId, studentId)
                                .eq(ArchiveMaterial::getReviewStatus, "已归档"));
                data.put("archivedMaterialCount", archivedMaterialCount);
                data.put("totalRequiredMaterials", 3);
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
}
