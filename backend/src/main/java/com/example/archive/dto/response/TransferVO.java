package com.example.archive.dto.response;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class TransferVO {
    private Long id;
    private String transferNo;
    private Long studentId;
    private String studentName;
    private String studentNoField;
    private String college;
    private String major;
    private String className;
    private Long applicantId;
    private String applicantName;
    private String receiverUnit;
    private String receiverAddress;
    private String receiverContact;
    private String receiverPhone;
    private String proofFilePath;
    private String proofFileName;
    private String proofFileExt;
    private String status;
    private Long reviewUserId;
    private String expressCompany;
    private String expressNo;
    private LocalDateTime shipDate;
    private LocalDateTime receiveDate;
    private String receiverSign;
    private String applyTime;
    private String reviewTime;
    private LocalDateTime createdAt;

    public void setApplyTime(LocalDateTime time) {
        this.applyTime = time != null ? time.toString().replace("T", " ") : null;
    }
}
