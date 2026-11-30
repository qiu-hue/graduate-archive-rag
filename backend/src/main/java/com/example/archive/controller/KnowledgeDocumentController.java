package com.example.archive.controller;

import com.example.archive.common.Result;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.dto.request.KnowledgeDocumentRuleRequest;
import com.example.archive.dto.response.KnowledgeDocumentVO;
import com.example.archive.service.impl.KnowledgeDocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/api/system/knowledge")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class KnowledgeDocumentController {

    private final KnowledgeDocumentService knowledgeDocumentService;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status
    ) {
        return Result.ok(knowledgeDocumentService.page(page, size, keyword, status));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String roles,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime effectiveAt,
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDateTime expiresAt
    ) {
        return Result.ok(knowledgeDocumentService.upload(
                file,
                title,
                roles,
                effectiveAt,
                expiresAt
        ));
    }

    @PutMapping("/{id}")
    public Result<KnowledgeDocumentVO> updateRules(
            @PathVariable Long id,
            @Valid @RequestBody KnowledgeDocumentRuleRequest request
    ) {
        return Result.ok(knowledgeDocumentService.updateRules(id, request));
    }

    @PutMapping("/{id}/status")
    public Result<Map<String, Object>> updateStatus(
            @PathVariable Long id,
            @RequestBody Map<String, Boolean> body
    ) {
        Boolean enabled = body.get("enabled");
        if (enabled == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "缺少 enabled 参数");
        }
        return Result.ok(knowledgeDocumentService.updateStatus(
                id,
                enabled
        ));
    }

    @PostMapping("/reindex")
    public Result<Map<String, Object>> reindex() {
        return Result.ok(knowledgeDocumentService.reindex());
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        KnowledgeDocumentVO document = knowledgeDocumentService.getById(id);
        Path path = knowledgeDocumentService.getFilePath(id);
        String encodedName = URLEncoder.encode(
                document.getFileName(),
                StandardCharsets.UTF_8
        ).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename*=UTF-8''" + encodedName
                )
                .body(new FileSystemResource(path));
    }
}
