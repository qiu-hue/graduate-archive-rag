package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.entity.TransferRecord;
import com.example.archive.entity.Student;
import com.example.archive.mapper.TransferRecordMapper;
import com.example.archive.mapper.StudentMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class TransferService {

    private final TransferRecordMapper transferMapper;
    private final StudentMapper studentMapper;

    public Page<TransferRecord> page(int page, int size, String status, String studentName) {
        LambdaQueryWrapper<TransferRecord> w = new LambdaQueryWrapper<>();
        if (status != null) w.eq(TransferRecord::getStatus, status);
        w.orderByDesc(TransferRecord::getCreatedAt);
        return transferMapper.selectPage(new Page<>(page, size), w);
    }

    public TransferRecord getById(Long id) {
        TransferRecord t = transferMapper.selectById(id);
        if (t == null) throw new BusinessException(ResultCode.NOT_FOUND, "转递记录不存在");
        return t;
    }

    public void apply(TransferRecord record, Long applicantId) {
        Student student = studentMapper.selectById(record.getStudentId());
        if (student == null) throw new BusinessException(ResultCode.NOT_FOUND, "学生不存在");
        if (!"已归档".equals(student.getArchiveStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "档案未归档，无法申请调档");
        }
        record.setTransferNo("TF-" + System.currentTimeMillis());
        record.setApplicantId(applicantId);
        record.setStatus("待审核");
        transferMapper.insert(record);
    }

    public void review(Long id, String action, Long reviewerId) {
        TransferRecord t = getById(id);
        if (!"待审核".equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能审核待审核的申请");
        }
        if ("approve".equals(action)) {
            t.setStatus("审核通过");
        } else {
            t.setStatus("已退回");
        }
        t.setReviewUserId(reviewerId);
        transferMapper.updateById(t);
    }

    public void organize(Long id) {
        TransferRecord t = getById(id);
        if (!"审核通过".equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能对审核通过的记录进行整理");
        }
        t.setStatus("整理中");
        transferMapper.updateById(t);
    }

    public void ship(Long id, String company, String expressNo) {
        TransferRecord t = getById(id);
        if (!"已寄出".equals(t.getStatus()) && !"整理中".equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能寄出整理中的档案");
        }
        t.setStatus("已寄出");
        t.setExpressCompany(company);
        t.setExpressNo(expressNo);
        t.setShipDate(LocalDateTime.now());
        transferMapper.updateById(t);
    }

    public void confirmReceive(Long id) {
        TransferRecord t = getById(id);
        if (!"已寄出".equals(t.getStatus())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只能签收已寄出的档案");
        }
        t.setStatus("已签收");
        t.setReceiveDate(LocalDateTime.now());
        transferMapper.updateById(t);
    }
}
