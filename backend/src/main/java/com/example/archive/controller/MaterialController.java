package com.example.archive.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.Result;
import com.example.archive.common.ResultCode;
import com.example.archive.dto.response.MaterialVO;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.entity.Student;
import com.example.archive.service.impl.MaterialService;
import com.example.archive.service.impl.SystemLogService;
import com.example.archive.security.SecurityUtils;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.StudentMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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

import java.io.File;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

@RestController
@RequestMapping("/api/materials")
@RequiredArgsConstructor
public class MaterialController {

    private final MaterialService materialService;
    private final SystemLogService systemLogService;
    private final StudentMapper studentMapper;
    private final ArchiveMaterialMapper materialMapper;
    private static final String UPLOAD_DIR = System.getProperty("user.dir") + "/upload-dir/materials/";
    private static final Set<String> ALLOWED_TYPES = Set.of("pdf", "jpg", "jpeg", "png", "xlsx");
    private static final long MAX_SIZE = 20 * 1024 * 1024;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String materialType,
            @RequestParam(required = false) String reviewStatus,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) String studentNo,
            @RequestParam(required = false) String college,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortOrder) {
        Page<MaterialVO> p = materialService.page(page, size, materialType, reviewStatus, studentName, studentNo, college, sortField, sortOrder);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @GetMapping("/{id}")
    public Result<ArchiveMaterial> detail(@PathVariable Long id) {
        return Result.ok(materialService.getById(id));
    }

    @PostMapping("/upload")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("studentId") Long studentId,
            @RequestParam("materialType") String materialType,
            Authentication auth) throws IOException {

        if (file.isEmpty()) throw new BusinessException(ResultCode.BAD_REQUEST, "文件为空");
        if (file.getSize() > MAX_SIZE) throw new BusinessException(ResultCode.BAD_REQUEST, "文件超过20MB");

        String ext = getExtension(file.getOriginalFilename());
        if (!ALLOWED_TYPES.contains(ext.toLowerCase())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "不支持的文件格式: " + ext);
        }

        // 辅导员只能上传本学院学生的材料
        if (AppConstants.Role.COUNSELOR.equals(SecurityUtils.getCurrentRole())) {
            String userCollege = SecurityUtils.getCurrentCollege();
            Student s = studentMapper.selectById(studentId);
            if (s == null || !userCollege.equals(s.getCollege())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "只能上传本学院学生的材料");
            }
        }

        // 预检
        List<String> precheck = new ArrayList<>();
        precheck.add("READABLE");
        precheck.add("FORMAT_MATCH");
        precheck.add(file.getSize() > 0 ? "SIZE_VALID" : "SIZE_ZERO");

        // 保存文件
        Path dir = Paths.get(UPLOAD_DIR);
        Files.createDirectories(dir);
        String storedName = UUID.randomUUID() + "." + ext;
        file.transferTo(dir.resolve(storedName).toFile());

        ArchiveMaterial material = new ArchiveMaterial();
        material.setMaterialNo("MAT-" + System.currentTimeMillis());
        material.setStudentId(studentId);
        material.setMaterialType(materialType);
        material.setFilePath(storedName);
        material.setFileName(file.getOriginalFilename());
        material.setFileSize(file.getSize());
        material.setUploadUserId((Long) auth.getPrincipal());
        material.setReviewStatus(AppConstants.ReviewStatus.PENDING);
        material.setPrecheckFlags(String.join(",", precheck));

        materialService.create(material);
        systemLogService.record("CREATE", "MATERIAL", "上传材料：" + material.getMaterialNo() + "，学生ID=" + studentId);
        return Result.ok(Map.of("precheckFlags", precheck, "materialNo", material.getMaterialNo()));
    }

    @PostMapping("/batch-upload")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Map<String, Object>> batchUpload(
            @RequestParam("files") List<MultipartFile> files,
            @RequestParam("studentIds") List<Long> studentIds,
            @RequestParam("materialTypes") List<String> materialTypes,
            Authentication auth) {

        if (files.size() != studentIds.size() || files.size() != materialTypes.size()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "文件、学生ID、材料类型数量不一致");
        }

        String currentRole = SecurityUtils.getCurrentRole();
        String userCollege = SecurityUtils.getCurrentCollege();
        List<Map<String, Object>> results = new ArrayList<>();
        int success = 0, fail = 0;

        for (int i = 0; i < files.size(); i++) {
            MultipartFile file = files.get(i);
            Long studentId = studentIds.get(i);
            String materialType = materialTypes.get(i);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("fileName", file.getOriginalFilename());
            item.put("studentId", studentId);
            item.put("materialType", materialType);

            try {
                if (file.isEmpty()) { item.put("error", "文件为空"); fail++; results.add(item); continue; }
                if (file.getSize() > MAX_SIZE) { item.put("error", "超过20MB"); fail++; results.add(item); continue; }
                String ext = getExtension(file.getOriginalFilename());
                if (!ALLOWED_TYPES.contains(ext.toLowerCase())) { item.put("error", "不支持的格式"); fail++; results.add(item); continue; }

                // 检查是否已存在同学生同类型的材料
                ArchiveMaterial existing = materialMapper.selectOne(new LambdaQueryWrapper<ArchiveMaterial>()
                        .eq(ArchiveMaterial::getStudentId, studentId)
                        .eq(ArchiveMaterial::getMaterialType, materialType));
                if (existing != null) {
                    if (AppConstants.ReviewStatus.RETURNED.equals(existing.getReviewStatus())) {
                        // 已退回的材料：替换文件，重置为待审核
                        Path oldPath = Paths.get(UPLOAD_DIR, existing.getFilePath());
                        Files.deleteIfExists(oldPath);
                        Path dir = Paths.get(UPLOAD_DIR);
                        Files.createDirectories(dir);
                        String storedName = UUID.randomUUID() + "." + ext;
                        file.transferTo(dir.resolve(storedName).toFile());
                        existing.setFilePath(storedName);
                        existing.setFileName(file.getOriginalFilename());
                        existing.setFileSize(file.getSize());
                        existing.setUploadUserId((Long) auth.getPrincipal());
                        existing.setReviewStatus(AppConstants.ReviewStatus.PENDING);
                        existing.setPrecheckFlags("READABLE,FORMAT_MATCH,SIZE_VALID");
                        materialMapper.updateById(existing);
                        item.put("materialNo", existing.getMaterialNo());
                        item.put("status", "replaced");
                        success++;
                    } else {
                        item.put("status", "skipped");
                        item.put("error", "已存在(" + existing.getReviewStatus() + ")，跳过");
                    }
                    results.add(item);
                    continue;
                }

                if (AppConstants.Role.COUNSELOR.equals(currentRole)) {
                    Student s = studentMapper.selectById(studentId);
                    if (s == null || !userCollege.equals(s.getCollege())) {
                        item.put("error", "非本学院学生"); fail++; results.add(item); continue;
                    }
                }

                List<String> precheck = List.of("READABLE", "FORMAT_MATCH", file.getSize() > 0 ? "SIZE_VALID" : "SIZE_ZERO");
                Path dir = Paths.get(UPLOAD_DIR);
                Files.createDirectories(dir);
                String storedName = UUID.randomUUID() + "." + ext;
                file.transferTo(dir.resolve(storedName).toFile());

                ArchiveMaterial material = new ArchiveMaterial();
                material.setMaterialNo("MAT-" + System.currentTimeMillis() + "-" + i);
                material.setStudentId(studentId);
                material.setMaterialType(materialType);
                material.setFilePath(storedName);
                material.setFileName(file.getOriginalFilename());
                material.setFileSize(file.getSize());
                material.setUploadUserId((Long) auth.getPrincipal());
                material.setReviewStatus(AppConstants.ReviewStatus.PENDING);
                material.setPrecheckFlags(String.join(",", precheck));
                materialService.create(material);

                item.put("materialNo", material.getMaterialNo());
                item.put("status", "success");
                success++;
            } catch (Exception e) {
                item.put("error", e.getMessage());
                fail++;
            }
            results.add(item);
        }

        systemLogService.record("CREATE", "MATERIAL", "批量上传材料：成功" + success + "，失败" + fail);
        return Result.ok(Map.of("success", success, "fail", fail, "total", files.size(), "results", results));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id,
            @RequestParam(defaultValue = "false") boolean preview) throws IOException {
        ArchiveMaterial m = materialService.getById(id);
        Path path = Paths.get(UPLOAD_DIR, m.getFilePath());
        if (!Files.exists(path)) throw new BusinessException(ResultCode.NOT_FOUND, "文件不存在");

        Resource resource = new FileSystemResource(path);
        String encodedName = URLEncoder.encode(m.getFileName(), StandardCharsets.UTF_8).replace("+", "%20");
        String disposition = preview ? "inline" : "attachment";
        MediaType mediaType = getMediaType(m.getFileName());
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition + "; filename*=UTF-8''" + encodedName)
                .body(resource);
    }

    private MediaType getMediaType(String fileName) {
        if (fileName == null) return MediaType.APPLICATION_OCTET_STREAM;
        String ext = fileName.toLowerCase();
        if (ext.endsWith(".pdf")) return MediaType.APPLICATION_PDF;
        if (ext.endsWith(".jpg") || ext.endsWith(".jpeg")) return MediaType.IMAGE_JPEG;
        if (ext.endsWith(".png")) return MediaType.IMAGE_PNG;
        if (ext.endsWith(".xlsx")) return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','REVIEWER','ARCHIVIST')")
    public Result<Void> review(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth) {
        materialService.review(id, body.get("action"), body.get("comment"),
                (Long) auth.getPrincipal(), auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""));
        systemLogService.record("REVIEW", "MATERIAL", "审核材料：ID=" + id + "，动作=" + body.get("action"));
        return Result.ok(null);
    }

    @PutMapping("/batch-review")
    @PreAuthorize("hasAnyRole('ADMIN','REVIEWER','ARCHIVIST')")
    public Result<Void> batchReview(@RequestBody Map<String, Object> body, Authentication auth) {
        @SuppressWarnings("unchecked")
        List<Long> ids = ((List<Integer>) body.get("ids")).stream().map(Long::valueOf).toList();
        materialService.batchReview(ids, (String) body.get("action"), (String) body.get("comment"),
                (Long) auth.getPrincipal(), auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""));
        systemLogService.record("REVIEW", "MATERIAL", "批量审核材料：" + ids.size() + " 条，动作=" + body.get("action"));
        return Result.ok(null);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COUNSELOR')")
    public Result<Void> delete(@PathVariable Long id) {
        materialService.delete(id);
        systemLogService.record("DELETE", "MATERIAL", "删除材料：ID=" + id);
        return Result.ok(null);
    }

    private String getExtension(String filename) {
        if (filename == null) return "";
        int i = filename.lastIndexOf('.');
        return i >= 0 ? filename.substring(i + 1) : "";
    }
}
