package com.example.archive.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.Result;
import com.example.archive.dto.response.TransferVO;
import com.example.archive.entity.TransferRecord;
import com.example.archive.service.impl.TransferService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/transfer")
@RequiredArgsConstructor
public class TransferController {

    private final TransferService transferService;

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

    @PostMapping("/apply")
    @PreAuthorize("hasAnyRole('ADMIN','STUDENT')")
    public Result<Void> apply(@RequestBody TransferRecord record, Authentication auth) {
        transferService.apply(record, (Long) auth.getPrincipal());
        return Result.ok(null);
    }

    @PutMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> review(@PathVariable Long id, @RequestBody Map<String, String> body, Authentication auth) {
        transferService.review(id, body.get("action"), (Long) auth.getPrincipal());
        return Result.ok(null);
    }

    @PutMapping("/{id}/organize")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> organize(@PathVariable Long id) {
        transferService.organize(id);
        return Result.ok(null);
    }

    @PutMapping("/{id}/ship")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> ship(@PathVariable Long id, @RequestBody Map<String, String> body) {
        transferService.ship(id, body.get("company"), body.get("expressNo"));
        return Result.ok(null);
    }

    @PostMapping("/{id}/confirm-receive")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<Void> confirmReceive(@PathVariable Long id) {
        transferService.confirmReceive(id);
        return Result.ok(null);
    }

    @GetMapping("/{id}/print-letter")
    @PreAuthorize("hasAnyRole('ADMIN','ARCHIVIST')")
    public Result<TransferVO> printLetter(@PathVariable Long id) {
        return Result.ok(transferService.getVoById(id));
    }
}
