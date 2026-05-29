package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.archive.common.Result;
import com.example.archive.entity.Student;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.TransferRecord;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.TransferRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final StudentMapper studentMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final TransferRecordMapper transferMapper;

    @GetMapping("/summary")
    public Result<Map<String, Object>> summary(Authentication auth) {
        String role = auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", "");

        long studentTotal = studentMapper.selectCount(new LambdaQueryWrapper<Student>().ne(Student::getStatus, "已删除"));
        long archivedCount = studentMapper.selectCount(new LambdaQueryWrapper<Student>().eq(Student::getArchiveStatus, "已归档").ne(Student::getStatus, "已删除"));
        long pendingMaterial = materialMapper.selectCount(new LambdaQueryWrapper<ArchiveMaterial>().eq(ArchiveMaterial::getReviewStatus, "待审核"));
        long pendingTransfer = transferMapper.selectCount(new LambdaQueryWrapper<TransferRecord>().eq(TransferRecord::getStatus, "待审核"));

        return Result.ok(Map.of(
            "studentTotal", studentTotal,
            "archivedCount", archivedCount,
            "pendingMaterial", pendingMaterial,
            "pendingTransfer", pendingTransfer
        ));
    }
}
