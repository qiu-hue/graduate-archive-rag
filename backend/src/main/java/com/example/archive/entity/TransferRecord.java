package com.example.archive.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("transferrecords")
public class TransferRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String transferNo;
    private Long studentId;
    private Long applicantId;
    private String receiverUnit;
    private String receiverAddress;
    private String receiverContact;
    private String receiverPhone;
    private String proofFilePath;
    private String status;
    private Long reviewUserId;
    private String expressCompany;
    private String expressNo;
    private LocalDateTime shipDate;
    private LocalDateTime receiveDate;
    private String receiverSign;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
