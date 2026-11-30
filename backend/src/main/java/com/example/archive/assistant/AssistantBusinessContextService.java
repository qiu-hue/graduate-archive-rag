package com.example.archive.assistant;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.archive.common.AppConstants;
import com.example.archive.entity.TransferRecord;
import com.example.archive.mapper.TransferRecordMapper;
import com.example.archive.service.impl.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AssistantBusinessContextService {

    private final StudentService studentService;
    private final TransferRecordMapper transferRecordMapper;

    public Map<String, Object> currentUserFacts(AssistantUserContext context) {
        String role = context.role();
        Map<String, Object> facts = new LinkedHashMap<>();
        facts.put("role", role);
        facts.put("college", context.college());

        if (!AppConstants.Role.STUDENT.equals(role)) {
            return facts;
        }

        Long studentId = context.studentId();
        if (studentId == null || studentId <= 0) {
            facts.put("studentBinding", "当前账号未关联学生档案");
            return facts;
        }

        Map<String, Object> progress = studentService.getArchiveProgress(studentId);
        facts.put("archiveStatus", progress.get("computedArchiveStatus"));
        facts.put("archiveCompleteness", progress.get("archiveCompleteness"));
        facts.put("archiveCompletenessRate", progress.get("archiveCompletenessRate"));
        facts.put("missingMaterials", progress.getOrDefault("missingMaterials", List.of()));
        facts.put("requiredMaterialCount", progress.get("totalRequiredMaterials"));

        TransferRecord latestTransfer = transferRecordMapper.selectOne(
                new LambdaQueryWrapper<TransferRecord>()
                        .eq(TransferRecord::getStudentId, studentId)
                        .orderByDesc(TransferRecord::getCreatedAt)
                        .last("LIMIT 1")
        );
        facts.put("latestTransferStatus",
                latestTransfer == null ? "无" : latestTransfer.getStatus());
        return facts;
    }
}
