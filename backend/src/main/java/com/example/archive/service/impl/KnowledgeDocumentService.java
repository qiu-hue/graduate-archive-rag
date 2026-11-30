package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.assistant.RagInternalClient;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.dto.request.KnowledgeDocumentRuleRequest;
import com.example.archive.dto.response.KnowledgeDocumentVO;
import com.example.archive.entity.KnowledgeDocument;
import com.example.archive.mapper.KnowledgeDocumentMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class KnowledgeDocumentService {

    public static final String STATUS_ENABLED = "ENABLED";
    public static final String STATUS_DISABLED = "DISABLED";

    private static final long MAX_PDF_SIZE = 20L * 1024 * 1024;
    private static final int MAX_TEXT_LENGTH = 300_000;
    private static final Set<String> ALLOWED_ROLES = Set.of(
            "ALL",
            AppConstants.Role.ADMIN,
            AppConstants.Role.COUNSELOR,
            AppConstants.Role.REVIEWER,
            AppConstants.Role.ARCHIVIST,
            AppConstants.Role.STUDENT
    );
    private static final Path KNOWLEDGE_DIR = Paths.get(
            System.getProperty("user.dir"),
            "upload-dir",
            "knowledge"
    ).toAbsolutePath().normalize();
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final KnowledgeDocumentMapper documentMapper;
    private final RagInternalClient ragClient;
    private final SystemLogService systemLogService;

    public Map<String, Object> page(
            int page,
            int size,
            String keyword,
            String status
    ) {
        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(query -> query
                    .like(KnowledgeDocument::getTitle, keyword.trim())
                    .or()
                    .like(KnowledgeDocument::getFileName, keyword.trim()));
        }
        if (StringUtils.hasText(status)) {
            wrapper.eq(KnowledgeDocument::getStatus, status.trim().toUpperCase(Locale.ROOT));
        }
        wrapper.orderByDesc(KnowledgeDocument::getCreatedAt);
        Page<KnowledgeDocument> result = documentMapper.selectPage(
                new Page<>(Math.max(1, page), Math.min(Math.max(1, size), 100)),
                wrapper
        );
        List<KnowledgeDocumentVO> records = result.getRecords().stream()
                .map(this::toVo)
                .toList();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("records", records);
        data.put("total", result.getTotal());
        data.put("page", result.getCurrent());
        data.put("size", result.getSize());
        return data;
    }

    public Map<String, Object> upload(
            MultipartFile file,
            String title,
            String roles,
            LocalDateTime effectiveAt,
            LocalDateTime expiresAt
    ) {
        validatePdf(file);
        validateValidity(effectiveAt, expiresAt);
        List<String> normalizedRoles = normalizeRoles(parseRoles(roles));
        String extractedText = extractText(file);
        String normalizedTitle = StringUtils.hasText(title)
                ? title.trim()
                : removePdfExtension(file.getOriginalFilename());
        if (normalizedTitle.length() > 200) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文档标题不能超过200字");
        }

        String fileName = sanitizeFileName(file.getOriginalFilename());
        String storedName = UUID.randomUUID().toString().replace("-", "") + ".pdf";
        Path target = KNOWLEDGE_DIR.resolve(storedName).normalize();
        if (!target.startsWith(KNOWLEDGE_DIR)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件路径不合法");
        }
        try {
            Files.createDirectories(KNOWLEDGE_DIR);
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException error) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "PDF 文件保存失败");
        }

        KnowledgeDocument document = new KnowledgeDocument();
        document.setTitle(normalizedTitle);
        document.setFileName(fileName);
        document.setFilePath(target.toString());
        document.setFileSize(file.getSize());
        document.setContentText(extractedText);
        document.setRoles(String.join(",", normalizedRoles));
        document.setStatus(STATUS_ENABLED);
        document.setEffectiveAt(effectiveAt);
        document.setExpiresAt(expiresAt);
        document.setUploadUserId(SecurityUtils.getCurrentUserId());
        documentMapper.insert(document);

        systemLogService.record(
                "CREATE",
                "KNOWLEDGE",
                "上传知识文档：" + normalizedTitle + " (" + fileName + ")"
        );
        Map<String, Object> syncResult = syncRagSafely();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("document", getById(document.getId()));
        data.put("ragSync", syncResult);
        return data;
    }

    public KnowledgeDocumentVO updateRules(
            Long id,
            KnowledgeDocumentRuleRequest request
    ) {
        KnowledgeDocument document = getEntity(id);
        validateValidity(request.getEffectiveAt(), request.getExpiresAt());
        document.setTitle(request.getTitle().trim());
        document.setRoles(String.join(",", normalizeRoles(request.getRoles())));
        document.setEffectiveAt(request.getEffectiveAt());
        document.setExpiresAt(request.getExpiresAt());
        documentMapper.updateById(document);
        systemLogService.record("UPDATE", "KNOWLEDGE", "更新知识文档规则：" + document.getTitle());
        syncRagSafely();
        return getById(id);
    }

    public Map<String, Object> updateStatus(Long id, boolean enabled) {
        KnowledgeDocument document = getEntity(id);
        document.setStatus(enabled ? STATUS_ENABLED : STATUS_DISABLED);
        documentMapper.updateById(document);
        systemLogService.record(
                "UPDATE",
                "KNOWLEDGE",
                (enabled ? "启用" : "禁用") + "知识文档：" + document.getTitle()
        );
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("document", getById(id));
        data.put("ragSync", syncRagSafely());
        return data;
    }

    public Map<String, Object> reindex() {
        Map<String, Object> result = syncRag();
        systemLogService.record("UPDATE", "KNOWLEDGE", "手动重建智能客服知识索引");
        return result;
    }

    public KnowledgeDocumentVO getById(Long id) {
        return toVo(getEntity(id));
    }

    public Path getFilePath(Long id) {
        KnowledgeDocument document = getEntity(id);
        Path path = Paths.get(document.getFilePath()).toAbsolutePath().normalize();
        if (!path.startsWith(KNOWLEDGE_DIR) || !Files.isRegularFile(path)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "PDF 文件不存在");
        }
        return path;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void synchronizeOnStartup() {
        try {
            syncRag();
            log.info("启动时知识索引同步完成");
        } catch (Exception error) {
            log.warn("启动时知识索引同步失败，可在知识库管理中手动重建: {}",
                    error.getClass().getSimpleName());
        }
    }

    private Map<String, Object> syncRagSafely() {
        try {
            return syncRag();
        } catch (Exception error) {
            log.warn("知识索引同步失败: {}", error.getClass().getSimpleName());
            return Map.of(
                    "synced", false,
                    "message", "文档已保存，但 RAG 索引同步失败，请稍后点击重建索引"
            );
        }
    }

    private Map<String, Object> syncRag() {
        List<KnowledgeDocument> documents = documentMapper.selectList(
                new LambdaQueryWrapper<KnowledgeDocument>()
                        .eq(KnowledgeDocument::getStatus, STATUS_ENABLED)
                        .orderByAsc(KnowledgeDocument::getId)
        );
        List<RagInternalClient.DynamicKnowledgeDocument> payload = documents.stream()
                .map(document -> new RagInternalClient.DynamicKnowledgeDocument(
                        document.getId(),
                        document.getTitle(),
                        document.getFileName(),
                        splitRoles(document.getRoles()),
                        document.getContentText(),
                        formatTime(document.getEffectiveAt()),
                        formatTime(document.getExpiresAt())
                ))
                .toList();
        Map<String, Object> rebuilt = ragClient.rebuild(payload);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("synced", true);
        result.putAll(rebuilt);
        return result;
    }

    private KnowledgeDocument getEntity(Long id) {
        KnowledgeDocument document = documentMapper.selectById(id);
        if (document == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "知识文档不存在");
        }
        return document;
    }

    private KnowledgeDocumentVO toVo(KnowledgeDocument document) {
        KnowledgeDocumentVO vo = new KnowledgeDocumentVO();
        vo.setId(document.getId());
        vo.setTitle(document.getTitle());
        vo.setFileName(document.getFileName());
        vo.setFileSize(document.getFileSize());
        vo.setRoles(splitRoles(document.getRoles()));
        vo.setStatus(document.getStatus());
        vo.setActiveNow(isActiveNow(document));
        vo.setEffectiveAt(document.getEffectiveAt());
        vo.setExpiresAt(document.getExpiresAt());
        vo.setCreatedAt(document.getCreatedAt());
        vo.setUpdatedAt(document.getUpdatedAt());
        return vo;
    }

    private boolean isActiveNow(KnowledgeDocument document) {
        if (!STATUS_ENABLED.equals(document.getStatus())) return false;
        LocalDateTime now = LocalDateTime.now();
        if (document.getEffectiveAt() != null && now.isBefore(document.getEffectiveAt())) {
            return false;
        }
        return document.getExpiresAt() == null || now.isBefore(document.getExpiresAt());
    }

    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择 PDF 文件");
        }
        if (file.getSize() > MAX_PDF_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "PDF 文件不能超过20MB");
        }
        String fileName = file.getOriginalFilename();
        if (!StringUtils.hasText(fileName)
                || !fileName.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只允许上传 PDF 文件");
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(5);
            if (!Arrays.equals(header, "%PDF-".getBytes(StandardCharsets.US_ASCII))) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "文件内容不是有效的 PDF");
            }
        } catch (IOException error) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "PDF 文件读取失败");
        }
    }

    private String extractText(MultipartFile file) {
        try (PDDocument pdf = Loader.loadPDF(file.getBytes())) {
            if (pdf.getNumberOfPages() > 500) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "PDF 页数不能超过500页");
            }
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            String text = stripper.getText(pdf).trim();
            if (text.length() < 40) {
                throw new BusinessException(
                        ResultCode.BAD_REQUEST,
                        "PDF 没有提取到足够文字，扫描版 PDF 请先进行 OCR"
                );
            }
            if (text.length() > MAX_TEXT_LENGTH) {
                throw new BusinessException(
                        ResultCode.BAD_REQUEST,
                        "PDF 提取文字超过30万字，请拆分后再上传"
                );
            }
            return text;
        } catch (BusinessException error) {
            throw error;
        } catch (Exception error) {
            log.warn("PDF 文本提取失败: {}", error.getClass().getSimpleName());
            throw new BusinessException(ResultCode.BAD_REQUEST, "PDF 无法解析");
        }
    }

    private void validateValidity(LocalDateTime effectiveAt, LocalDateTime expiresAt) {
        if (effectiveAt != null && expiresAt != null && !effectiveAt.isBefore(expiresAt)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "生效时间必须早于失效时间");
        }
    }

    private List<String> parseRoles(String rawRoles) {
        if (!StringUtils.hasText(rawRoles)) {
            return List.of("ALL");
        }
        return Arrays.stream(rawRoles.split("[,，]"))
                .map(String::trim)
                .filter(StringUtils::hasText)
                .toList();
    }

    private List<String> normalizeRoles(List<String> roles) {
        LinkedHashSet<String> normalized = roles.stream()
                .map(role -> role.trim().toUpperCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> invalid = normalized.stream()
                .filter(role -> !ALLOWED_ROLES.contains(role))
                .collect(Collectors.toSet());
        if (!invalid.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "存在非法角色");
        }
        if (normalized.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "适用范围不能为空");
        }
        if (normalized.contains("ALL")) {
            return List.of("ALL");
        }
        return new ArrayList<>(normalized);
    }

    private List<String> splitRoles(String roles) {
        return parseRoles(roles);
    }

    private String formatTime(LocalDateTime value) {
        return value == null ? "" : value.format(TIME_FORMAT);
    }

    private String removePdfExtension(String fileName) {
        if (!StringUtils.hasText(fileName)) return "未命名文档";
        int index = fileName.toLowerCase(Locale.ROOT).lastIndexOf(".pdf");
        return index > 0 ? fileName.substring(0, index) : fileName;
    }

    private String sanitizeFileName(String fileName) {
        if (!StringUtils.hasText(fileName)) return "document.pdf";
        String baseName = Paths.get(fileName).getFileName().toString();
        String sanitized = baseName.replaceAll("[\\\\/:*?\"<>|]", "_").trim();
        return sanitized.toLowerCase(Locale.ROOT).endsWith(".pdf")
                ? sanitized
                : sanitized + ".pdf";
    }
}
