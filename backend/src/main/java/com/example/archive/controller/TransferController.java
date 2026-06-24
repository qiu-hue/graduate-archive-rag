package com.example.archive.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.BusinessException;
import com.example.archive.common.Result;
import com.example.archive.common.ResultCode;
import com.example.archive.dto.response.TransferVO;
import com.example.archive.entity.TransferRecord;
import com.example.archive.service.impl.SystemLogService;
import com.example.archive.service.impl.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;
    private final SystemLogService systemLogService;
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + "/upload-dir/transfers/";
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "pdf", "jpg", "jpeg", "png", "doc", "docx", "ppt", "pptx", "xls", "xlsx"
    );
    private static final long MAX_SIZE = 30 * 1024 * 1024;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String studentName) {
        Page<TransferVO> p = transferService.page(page, size, status, studentName);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @GetMapping("/{id}")
    public Result<TransferVO> detail(@PathVariable Long id) {
        return Result.ok(transferService.getVoById(id));
    }

    @PostMapping(value = "/apply", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','STUDENT')")
    public Result<Void> apply(@RequestBody TransferRecord record, Authentication auth) {
        transferService.apply(record, (Long) auth.getPrincipal());
        systemLogService.record("CREATE", "TRANSFER", "提交调档申请：学生ID=" + record.getStudentId());
        return Result.ok(null);
    }

    @PostMapping(value = "/apply", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAnyRole('ADMIN','STUDENT')")
    public Result<Void> applyWithProof(
            @RequestParam("studentId") Long studentId,
            @RequestParam("receiverUnit") String receiverUnit,
            @RequestParam("receiverAddress") String receiverAddress,
            @RequestParam("receiverContact") String receiverContact,
            @RequestParam("receiverPhone") String receiverPhone,
            @RequestParam(value = "proofFile", required = false) MultipartFile proofFile,
            Authentication auth) throws IOException {
        TransferRecord record = new TransferRecord();
        record.setStudentId(studentId);
        record.setReceiverUnit(receiverUnit);
        record.setReceiverAddress(receiverAddress);
        record.setReceiverContact(receiverContact);
        record.setReceiverPhone(receiverPhone);
        if (proofFile != null && !proofFile.isEmpty()) {
            record.setProofFilePath(saveProofFile(proofFile));
        }
        transferService.apply(record, (Long) auth.getPrincipal());
        systemLogService.record("CREATE", "TRANSFER", "提交调档申请：学生ID=" + studentId + "，含证明材料=" + (proofFile != null && !proofFile.isEmpty()));
        return Result.ok(null);
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> review(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth) {
        transferService.review(id, body.get("action"), (Long) auth.getPrincipal());
        systemLogService.record("REVIEW", "TRANSFER", "审核调档申请：ID=" + id + "，动作=" + body.get("action"));
        return Result.ok(null);
    }

    @PutMapping("/{id}/organize")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> organize(@PathVariable Long id) {
        transferService.organize(id);
        systemLogService.record("TRANSFER_STATUS_CHANGE", "TRANSFER", "调档记录开始整理：ID=" + id);
        return Result.ok(null);
    }

    @PutMapping("/{id}/ship")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> ship(@PathVariable Long id, @RequestBody Map<String, String> body) {
        transferService.ship(id, body.get("company"), body.get("expressNo"));
        systemLogService.record("TRANSFER_STATUS_CHANGE", "TRANSFER", "调档记录寄出：ID=" + id + "，快递=" + body.get("company") + "/" + body.get("expressNo"));
        return Result.ok(null);
    }

    @PostMapping("/{id}/confirm-receive")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> confirmReceive(@PathVariable Long id) {
        transferService.confirmReceive(id);
        systemLogService.record("TRANSFER_STATUS_CHANGE", "TRANSFER", "调档记录签收：ID=" + id);
        return Result.ok(null);
    }

    @GetMapping("/{id}/print-letter")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<TransferVO> printLetter(@PathVariable Long id) {
        return Result.ok(transferService.getVoById(id));
    }

    @GetMapping("/{id}/proof")
    public ResponseEntity<Resource> downloadProof(@PathVariable Long id) throws IOException {
        TransferRecord record = transferService.getById(id);
        String storedName = transferService.proofStoredName(record);
        String originalName = transferService.proofOriginalName(record);
        if (storedName == null || storedName.isBlank()) {
            throw new BusinessException(ResultCode.NOT_FOUND, "未上传转递证明材料");
        }
        Path path = Paths.get(UPLOAD_DIR, storedName);
        if (!Files.exists(path)) {
            throw new BusinessException(ResultCode.NOT_FOUND, "转递证明文件不存在");
        }
        Resource resource = new FileSystemResource(path);
        String encodedName = URLEncoder.encode(originalName, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encodedName)
                .body(resource);
    }

    private String saveProofFile(MultipartFile file) throws IOException {
        if (file.getSize() > MAX_SIZE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "证明文件不能超过30MB");
        }
        String originalName = file.getOriginalFilename() == null ? "proof" : file.getOriginalFilename();
        String ext = getExtension(originalName);
        if (!ALLOWED_TYPES.contains(ext.toLowerCase())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的证明文件格式: " + ext);
        }
        Path dir = Paths.get(UPLOAD_DIR);
        Files.createDirectories(dir);
        String storedName = UUID.randomUUID() + "." + ext.toLowerCase();
        file.transferTo(dir.resolve(storedName).toFile());
        return storedName + "||" + originalName.replace("|", "_");
    }

    private String getExtension(String filename) {
        int i = filename.lastIndexOf('.');
        return i >= 0 ? filename.substring(i + 1) : "";
    }
}
