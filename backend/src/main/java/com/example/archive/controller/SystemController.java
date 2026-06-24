package com.example.archive.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.Result;
import com.example.archive.common.ResultCode;
import com.example.archive.entity.User;
import com.example.archive.entity.Role;
import com.example.archive.entity.SystemLog;
import com.example.archive.mapper.SystemLogMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.mapper.RoleMapper;
import com.example.archive.service.impl.SystemLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class SystemController {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final SystemLogMapper systemLogMapper;
    private final SystemLogService systemLogService;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/users")
    public Result<Map<String, Object>> listUsers(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        LambdaQueryWrapper<User> w = new LambdaQueryWrapper<>();
        w.orderByDesc(User::getCreatedAt);
        Page<User> p = userMapper.selectPage(new Page<>(page, size), w);
        List<Map<String, Object>> records = p.getRecords().stream().map(u -> {
            Role r = roleMapper.selectById(u.getRoleId());
            Map<String, Object> m = new java.util.HashMap<>();
            m.put("id", u.getId()); m.put("username", u.getUsername()); m.put("realName", u.getRealName());
            m.put("roleId", u.getRoleId()); m.put("roleName", r != null ? r.getRoleName() : "");
            m.put("college", u.getCollege() != null ? u.getCollege() : "");
            m.put("status", u.getStatus()); m.put("lastLoginTime", u.getLastLoginTime());
            m.put("loginFailCount", u.getLoginFailCount()); m.put("createdAt", u.getCreatedAt());
            return m;
        }).toList();
        return Result.ok(Map.of("records", records, "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @PutMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        u.setStatus(body.get("status"));
        userMapper.updateById(u);
        systemLogService.record("UPDATE", "USER", "修改用户状态：" + u.getUsername() + " -> " + body.get("status"));
        return Result.ok(null);
    }

    @PostMapping("/users/{id}/reset-password")
    public Result<Void> resetPassword(@PathVariable Long id) {
        User u = userMapper.selectById(id);
        if (u == null) throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        u.setPassword(passwordEncoder.encode("123456"));
        u.setMustChangePassword(true);
        userMapper.updateById(u);
        systemLogService.record("UPDATE", "USER", "重置用户密码：" + u.getUsername());
        return Result.ok(null);
    }

    @GetMapping("/roles")
    public Result<List<Role>> listRoles() {
        return Result.ok(roleMapper.selectList(null));
    }

    @GetMapping("/logs")
    public Result<Map<String, Object>> listLogs(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String operationType,
            @RequestParam(required = false) String operationModule) {
        LambdaQueryWrapper<SystemLog> w = new LambdaQueryWrapper<>();
        if (org.springframework.util.StringUtils.hasText(username)) {
            w.like(SystemLog::getUsername, username);
        }
        if (org.springframework.util.StringUtils.hasText(operationType)) {
            w.eq(SystemLog::getOperationType, operationType);
        }
        if (org.springframework.util.StringUtils.hasText(operationModule)) {
            w.eq(SystemLog::getOperationModule, operationModule);
        }
        w.orderByDesc(SystemLog::getCreatedAt);
        Page<SystemLog> p = systemLogMapper.selectPage(new Page<>(page, size), w);
        return Result.ok(Map.of("records", p.getRecords(), "total", p.getTotal(), "page", p.getCurrent(), "size", p.getSize()));
    }

    @PostMapping("/users")
    public Result<Void> createUser(@RequestBody Map<String, Object> body) {
        User u = new User();
        u.setUsername((String) body.get("username"));
        u.setRealName((String) body.get("realName"));
        u.setPassword(passwordEncoder.encode("123456"));
        u.setRoleId(Long.valueOf(body.get("roleId").toString()));
        u.setCollege((String) body.getOrDefault("college", ""));
        u.setStatus(AppConstants.UserStatus.NORMAL);
        u.setMustChangePassword(true);
        userMapper.insert(u);
        systemLogService.record("CREATE", "USER", "创建用户：" + u.getUsername());
        return Result.ok(null);
    }
}
