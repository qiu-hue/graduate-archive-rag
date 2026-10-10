package com.example.archive.service.impl;

import com.example.archive.entity.SystemLog;
import com.example.archive.entity.User;
import com.example.archive.mapper.SystemLogMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SystemLogService {

    private final SystemLogMapper systemLogMapper;
    private final UserMapper userMapper;

    public void record(String operationType, String operationModule, String detail) {
        Long userId = SecurityUtils.getCurrentUserId();
        String username = "";
        if (userId != null) {
            User user = userMapper.selectById(userId);
            username = user != null ? user.getUsername() : "";
        }
        record(userId, username, operationType, operationModule, detail, null);
    }

    public void recordLogin(Long userId, String username, String detail) {
        record(userId, username, "LOGIN", "SYSTEM", detail, null);
    }

    /**
     * 记录尚未建立登录态的操作（如自助注册）所属的用户。
     */
    public void recordForUser(Long userId, String username, String operationType, String operationModule, String detail) {
        record(userId, username, operationType, operationModule, detail, null);
    }

    private void record(Long userId, String username, String operationType, String operationModule, String detail, String ipAddress) {
        SystemLog log = new SystemLog();
        log.setUserId(userId);
        log.setUsername(username);
        log.setOperationType(operationType);
        log.setOperationModule(operationModule);
        log.setOperationDetail(detail);
        log.setIpAddress(ipAddress);
        systemLogMapper.insert(log);
    }
}
