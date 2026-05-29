package com.example.archive.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.entity.ArchiveMaterial;
import com.example.archive.service.impl.MaterialService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/materials")
@RequiredArgsConstructor
public class MaterialController {

    private final MaterialService materialService;

    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String materialType,
            @RequestParam(required = false) String reviewStatus,
            @RequestParam(required = false) String studentName) {
        Page<ArchiveMaterial> p = materialService.page(page, size, materialType, reviewStatus, studentName);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @GetMapping("/{id}")
    public Result<ArchiveMaterial> detail(@PathVariable Long id) {
        return Result.ok(materialService.getById(id));
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('REVIEWER','ARCHIVIST')")
    public Result<Void> review(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth) {
        materialService.review(id, body.get("action"), body.get("comment"),
                (Long) auth.getPrincipal(), auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""));
        return Result.ok(null);
    }

    @PutMapping("/batch-review")
    @PreAuthorize("hasAnyRole('REVIEWER','ARCHIVIST')")
    public Result<Void> batchReview(@RequestBody Map<String, Object> body, Authentication auth) {
        @SuppressWarnings("unchecked")
        List<Long> ids = ((List<Integer>) body.get("ids")).stream().map(Long::valueOf).toList();
        materialService.batchReview(ids, (String) body.get("action"), (String) body.get("comment"),
                (Long) auth.getPrincipal(), auth.getAuthorities().iterator().next().getAuthority().replace("ROLE_", ""));
        return Result.ok(null);
    }
}
