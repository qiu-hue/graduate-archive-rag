package com.example.archive.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("knowledge_documents")
public class KnowledgeDocument {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String title;
    private String fileName;
    private String filePath;
    private Long fileSize;
    private String contentText;
    private String roles;
    private String status;
    private LocalDateTime effectiveAt;
    private LocalDateTime expiresAt;
    private Long uploadUserId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
