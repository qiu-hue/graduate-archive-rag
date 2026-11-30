package com.example.archive.dto.request;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class KnowledgeDocumentRuleRequest {
    @NotBlank(message = "文档标题不能为空")
    @Size(max = 200, message = "文档标题不能超过200字")
    private String title;

    @NotNull(message = "适用范围不能为空")
    @Size(min = 1, max = 6, message = "适用范围必须选择一到六个角色")
    private List<String> roles = new ArrayList<>();

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime effectiveAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime expiresAt;
}
