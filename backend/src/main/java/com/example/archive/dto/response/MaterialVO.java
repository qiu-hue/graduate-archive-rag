package com.example.archive.dto.response;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class MaterialVO {
    private Long id;
    private String materialNo;
    private Long studentId;
    private String studentName;
    private String studentNoField;
    private String college;
    private String materialType;
    private String materialTypeLabel;
    private String filePath;
    private String fileName;
    private Long fileSize;
    private Long uploadUserId;
    private String uploadUserName;
    private String reviewStatus;
    private List<String> precheckFlags;
    private String initialReviewComment;
    private String finalReviewComment;
    private String initialReviewTime;
    private String finalReviewTime;
    private String uploadTime;

    public void setUploadTime(LocalDateTime time) {
        this.uploadTime = time != null ? time.toString().replace("T", " ") : null;
    }
}
