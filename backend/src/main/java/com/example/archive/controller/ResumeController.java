package com.example.archive.controller;

import com.example.archive.common.BusinessException;
import com.example.archive.common.Result;
import com.example.archive.security.SecurityUtils;
import com.example.archive.service.impl.ResumeService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/resume")
@RequiredArgsConstructor
@PreAuthorize("hasRole('STUDENT')")
public class ResumeController {

    private final ResumeService resumeService;

    @GetMapping("/profile")
    public Result<Map<String, Object>> profile() {
        return Result.ok(resumeService.buildProfile(currentStudentId()));
    }

    @PostMapping("/avatar")
    public Result<Map<String, Object>> uploadAvatar(@RequestParam("file") MultipartFile file) {
        return Result.ok(resumeService.saveAvatar(currentStudentId(), file));
    }

    @GetMapping("/avatar")
    public ResponseEntity<Resource> avatar() {
        Path path;
        try {
            path = resumeService.getAvatarPath(currentStudentId());
        } catch (BusinessException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
        MediaType mediaType = path.toString().toLowerCase().endsWith(".png")
                ? MediaType.IMAGE_PNG
                : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .contentType(mediaType)
                .body(new FileSystemResource(path));
    }

    @GetMapping("/download")
    public ResponseEntity<byte[]> download() {
        Long studentId = currentStudentId();
        Map<String, Object> profile = resumeService.buildProfile(studentId);
        Map<String, Object> student = objectMap(profile.get("student"));
        String name = student.get("name") == null ? "学生" : String.valueOf(student.get("name"));
        String filename = "个人简历-" + name + ".docx";
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename*=UTF-8''" + encoded)
                .body(resumeService.generateDocx(studentId, profile));
    }

    private Long currentStudentId() {
        Long studentId = SecurityUtils.getCurrentStudentId();
        if (studentId == null || studentId <= 0) {
            throw new com.example.archive.common.BusinessException(
                    com.example.archive.common.ResultCode.FORBIDDEN, "当前账号未关联学生信息");
        }
        return studentId;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> objectMap(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : Map.of();
    }
}
