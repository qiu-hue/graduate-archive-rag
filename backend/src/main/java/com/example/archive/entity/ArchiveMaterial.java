package com.example.archive.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("archivematerials")
public class ArchiveMaterial {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String materialNo;
    private Long studentId;
    private String materialType;
    private String filePath;
    private String fileName;
    private Long fileSize;
    private Long uploadUserId;
    private String reviewStatus;
    private String precheckFlags;
    private Long initialReviewUserId;
    private String initialReviewComment;
    private LocalDateTime initialReviewTime;
    private Long finalReviewUserId;
    private String finalReviewComment;
    private LocalDateTime finalReviewTime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
