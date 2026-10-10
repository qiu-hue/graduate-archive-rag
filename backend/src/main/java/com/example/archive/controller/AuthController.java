package com.example.archive.controller;

import com.example.archive.common.Result;
import com.example.archive.dto.request.LoginDTO;
import com.example.archive.dto.request.RegisterDTO;
import com.example.archive.service.impl.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@Valid @RequestBody LoginDTO dto) {
        return Result.ok(authService.login(dto));
    }

    @PostMapping("/register")
    public Result<Map<String, Object>> register(@Valid @RequestBody RegisterDTO dto) {
        return Result.ok("注册成功", authService.register(dto));
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        return Result.ok(null);
    }

    @PostMapping("/change-password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body, Authentication auth) {
        authService.changePassword((Long) auth.getPrincipal(), body.get("oldPassword"), body.get("newPassword"));
        return Result.ok(null);
    }
}
