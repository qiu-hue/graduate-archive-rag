package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.dto.response.TransferVO;
import com.example.archive.entity.TransferRecord;
import com.example.archive.entity.Student;
import com.example.archive.entity.User;
import com.example.archive.mapper.TransferRecordMapper;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final TransferRecordMapper transferMapper;
    private final StudentMapper studentMapper;
    private final UserMapper userMapper;

    public Page<TransferVO> page(int page, int size, String status, String studentName) {
        LambdaQueryWrapper<TransferRecord> w = new LambdaQueryWrapper<>();
        if (status != null) w.eq(TransferRecord::getStatus, status);

        String currentRole = SecurityUtils.getCurrentRole();
        if (AppConstants.Role.STUDENT.equals(currentRole)) {
            Long studentId = SecurityUtils.getCurrentStudentId();
            if (studentId != null && studentId > 0) w.eq(TransferRecord::getStudentId, studentId);
        } else if (AppConstants.Role.COUNSELOR.equals(currentRole) || AppConstants.Role.REVIEWER.equals(currentRole)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) {
                w.apply("student_id IN (SELECT id FROM students WHERE college = {0})", userCollege);
            }
        }

        w.orderByDesc(TransferRecord::getCreatedAt);
        Page<TransferRecord> raw = transferMapper.selectPage(new Page<>(page, size), w);
        return toVoPage(raw);
    }

    public TransferRecord getById(Long id) {
        TransferRecord t = transferMapper.selectById(id);
        if (t == null) throw new BusinessException(ResultCode.NOT_FOUND, "转递记录不存在");
        return t;
    }

    public TransferVO getVoById(Long id) {
        TransferRecord t = getById(id);
        return toVo(t);
    }

    public void apply(TransferRecord record, Long applicantId) {
        Student student = studentMapper.selectById(record.getStudentId());
        if (student == null) throw new BusinessException(ResultCode.NOT_FOUND, "学生不存在");
        if (!AppConstants.ArchiveStatus.ARCHIVED.equals(student.getArchiveStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "档案未归档，无法申请调档");
        }
        record.setTransferNo("TF-" + System.currentTimeMillis());
        record.setApplicantId(applicantId);
        record.setStatus(AppConstants.TransferStatus.PENDING);
        transferMapper.insert(record);
    }

    public String proofStoredName(TransferRecord record) {
        String proof = record.getProofFilePath();
        if (!StringUtils.hasText(proof)) return "";
        int split = proof.indexOf("||");
        return split >= 0 ? proof.substring(0, split) : proof;
    }

    public String proofOriginalName(TransferRecord record) {
        String proof = record.getProofFilePath();
        if (!StringUtils.hasText(proof)) return "";
        int split = proof.indexOf("||");
        if (split >= 0 && split + 2 < proof.length()) return proof.substring(split + 2);
        return proof;
    }

    public void review(Long id, String action, Long reviewerId) {
        TransferRecord t = getById(id);
        if (!AppConstants.TransferStatus.PENDING.equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能审核待审核的申请");
        }
        if ("approve".equals(action)) {
            t.setStatus(AppConstants.TransferStatus.APPROVED);
        } else {
            t.setStatus(AppConstants.TransferStatus.RETURNED);
        }
        t.setReviewUserId(reviewerId);
        transferMapper.updateById(t);
    }

    public void organize(Long id) {
        TransferRecord t = getById(id);
        if (!AppConstants.TransferStatus.APPROVED.equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能对审核通过的记录进行整理");
        }
        t.setStatus(AppConstants.TransferStatus.ORGANIZING);
        transferMapper.updateById(t);
    }

    public void ship(Long id, String company, String expressNo) {
        TransferRecord t = getById(id);
        if (!AppConstants.TransferStatus.SHIPPED.equals(t.getStatus())
                && !AppConstants.TransferStatus.ORGANIZING.equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能寄出整理中的档案");
        }
        t.setStatus(AppConstants.TransferStatus.SHIPPED);
        t.setExpressCompany(company);
        t.setExpressNo(expressNo);
        t.setShipDate(LocalDateTime.now());
        transferMapper.updateById(t);
    }

    public void confirmReceive(Long id) {
        TransferRecord t = getById(id);
        if (!AppConstants.TransferStatus.SHIPPED.equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能签收已寄出的档案");
        }
        t.setStatus(AppConstants.TransferStatus.RECEIVED);
        t.setReceiveDate(LocalDateTime.now());
        transferMapper.updateById(t);
    }

    private Page<TransferVO> toVoPage(Page<TransferRecord> raw) {
        Page<TransferVO> voPage = new Page<>(raw.getCurrent(), raw.getSize(), raw.getTotal());
        if (raw.getRecords().isEmpty()) return voPage;

        Set<Long> studentIds = raw.getRecords().stream().map(TransferRecord::getStudentId).collect(Collectors.toSet());
        Set<Long> userIds = raw.getRecords().stream().map(TransferRecord::getApplicantId).collect(Collectors.toSet());

        Map<Long, Student> studentMap = studentMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(Student::getId, s -> s));
        final Map<Long, String> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                        .collect(Collectors.toMap(User::getId, User::getRealName));

        List<TransferVO> vos = raw.getRecords().stream().map(r -> {
            TransferVO vo = new TransferVO();
            vo.setId(r.getId());
            vo.setTransferNo(r.getTransferNo());
            vo.setStudentId(r.getStudentId());
            Student s = studentMap.get(r.getStudentId());
            if (s != null) {
                vo.setStudentName(s.getName());
                vo.setStudentNoField(s.getStudentNo());
                vo.setCollege(s.getCollege());
                vo.setMajor(s.getMajor());
                vo.setClassName(s.getClassName());
            }
            vo.setApplicantId(r.getApplicantId());
            vo.setApplicantName(userMap.getOrDefault(r.getApplicantId(), ""));
            vo.setReceiverUnit(r.getReceiverUnit());
            vo.setReceiverAddress(r.getReceiverAddress());
            vo.setReceiverContact(r.getReceiverContact());
            vo.setReceiverPhone(r.getReceiverPhone());
            fillProofInfo(vo, r);
            vo.setStatus(r.getStatus());
            vo.setExpressCompany(r.getExpressCompany());
            vo.setExpressNo(r.getExpressNo());
            vo.setShipDate(r.getShipDate());
            vo.setReceiveDate(r.getReceiveDate());
            vo.setReceiverSign(r.getReceiverSign());
            vo.setApplyTime(r.getCreatedAt());
            vo.setCreatedAt(r.getCreatedAt());
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(vos);
        return voPage;
    }

    private TransferVO toVo(TransferRecord r) {
        TransferVO vo = new TransferVO();
        vo.setId(r.getId());
        vo.setTransferNo(r.getTransferNo());
        vo.setStudentId(r.getStudentId());
        Student s = studentMapper.selectById(r.getStudentId());
        if (s != null) {
            vo.setStudentName(s.getName());
            vo.setStudentNoField(s.getStudentNo());
            vo.setCollege(s.getCollege());
            vo.setMajor(s.getMajor());
            vo.setClassName(s.getClassName());
        }
        vo.setApplicantId(r.getApplicantId());
        vo.setReceiverUnit(r.getReceiverUnit());
        vo.setReceiverAddress(r.getReceiverAddress());
        vo.setReceiverContact(r.getReceiverContact());
        vo.setReceiverPhone(r.getReceiverPhone());
        fillProofInfo(vo, r);
        vo.setStatus(r.getStatus());
        vo.setExpressCompany(r.getExpressCompany());
        vo.setExpressNo(r.getExpressNo());
        vo.setShipDate(r.getShipDate());
        vo.setReceiveDate(r.getReceiveDate());
        vo.setApplyTime(r.getCreatedAt());
        vo.setCreatedAt(r.getCreatedAt());
        return vo;
    }

    private void fillProofInfo(TransferVO vo, TransferRecord record) {
        String originalName = proofOriginalName(record);
        vo.setProofFilePath(record.getProofFilePath());
        vo.setProofFileName(originalName);
        if (StringUtils.hasText(originalName) && originalName.contains(".")) {
            vo.setProofFileExt(originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase());
        }
    }
}
