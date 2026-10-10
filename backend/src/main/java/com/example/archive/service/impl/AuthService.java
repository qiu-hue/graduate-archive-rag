package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.archive.common.AppConstants;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.dto.request.LoginDTO;
import com.example.archive.dto.request.RegisterDTO;
import com.example.archive.entity.Role;
import com.example.archive.entity.Student;
import com.example.archive.entity.User;
import com.example.archive.mapper.RoleMapper;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final StudentMapper studentMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final SystemLogService systemLogService;

    public Map<String, Object> login(LoginDTO dto) {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername()));
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (AppConstants.UserStatus.DISABLED.equals(user.getStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已被禁用");
        }
        if (user.getLockUntil() != null && user.getLockUntil().isAfter(LocalDateTime.now())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已锁定，请稍后再试");
        }
        if (user.getPassword() == null || !passwordEncoder.matches(dto.getPassword(), user.getPassword())) {
            int failCount = (user.getLoginFailCount() == null ? 0 : user.getLoginFailCount()) + 1;
            user.setLoginFailCount(failCount);
            if (failCount >= 5) {
                user.setLockUntil(LocalDateTime.now().plusMinutes(30));
            }
            userMapper.updateById(user);
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }

        user.setLoginFailCount(0);
        user.setLockUntil(null);
        user.setLastLoginTime(LocalDateTime.now());
        userMapper.updateById(user);

        Role role = roleMapper.selectById(user.getRoleId());
        String token = jwtUtil.generateToken(user.getId(), user.getUsername(), role.getRoleCode(), user.getCollege(), user.getStudentId());
        systemLogService.recordLogin(user.getId(), user.getUsername(), "用户登录成功");

        return Map.of(
            "token", token,
            "userInfo", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "realName", user.getRealName(),
                "roleCode", role.getRoleCode(),
                "college", user.getCollege() == null ? "" : user.getCollege(),
                "mustChangePassword", user.getMustChangePassword(),
                "studentId", user.getStudentId() != null ? user.getStudentId() : 0
            )
        );
    }

    public void changePassword(Long userId, String oldPwd, String newPwd) {
        User user = userMapper.selectById(userId);
        if (!passwordEncoder.matches(oldPwd, user.getPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPwd));
        user.setMustChangePassword(false);
        userMapper.updateById(user);
    }

    /**
     * 毕业生自助注册：账号绑定学生档案，注册成功后直接返回登录态。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> register(RegisterDTO dto) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "两次输入的密码不一致");
        }

        Long usernameCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername().trim()));
        if (usernameCount != null && usernameCount > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "用户名已被注册");
        }

        String studentNo = dto.getStudentNo().trim();
        String realName = dto.getRealName().trim();
        Student student = studentMapper.selectOne(new LambdaQueryWrapper<Student>()
                .eq(Student::getStudentNo, studentNo));
        if (student != null) {
            if (AppConstants.StudentStatus.DELETED.equals(student.getStatus())) {
                throw new BusinessException(ResultCode.CONFLICT, "该学号不可用于注册");
            }
            if (!realName.equals(student.getName())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "学号与姓名不匹配，请核对后重试");
            }
        } else {
            student = new Student();
            student.setStudentNo(studentNo);
            student.setName(realName);
            student.setCollege(StringUtils.hasText(dto.getCollege()) ? dto.getCollege().trim() : null);
            student.setPhone(StringUtils.hasText(dto.getPhone()) ? dto.getPhone().trim() : null);
            student.setEmail(StringUtils.hasText(dto.getEmail()) ? dto.getEmail().trim() : null);
            student.setArchiveStatus(AppConstants.ArchiveStatus.NOT_ARCHIVED);
            student.setStatus(AppConstants.StudentStatus.NORMAL);
            studentMapper.insert(student);
        }

        Long boundCount = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getStudentId, student.getId()));
        if (boundCount != null && boundCount > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该学号已注册过账号，请直接登录");
        }

        Role role = roleMapper.selectOne(new LambdaQueryWrapper<Role>()
                .eq(Role::getRoleCode, AppConstants.Role.STUDENT));
        if (role == null) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "毕业生角色未初始化");
        }

        User user = new User();
        user.setUsername(dto.getUsername().trim());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setRealName(realName);
        user.setRoleId(role.getId());
        user.setCollege(student.getCollege());
        user.setStudentId(student.getId());
        user.setStatus(AppConstants.UserStatus.NORMAL);
        user.setLoginFailCount(0);
        user.setMustChangePassword(false);
        userMapper.insert(user);

        systemLogService.recordForUser(user.getId(), user.getUsername(), "CREATE", "USER",
                "毕业生自助注册账号：" + studentNo);

        String token = jwtUtil.generateToken(user.getId(), user.getUsername(),
                role.getRoleCode(), user.getCollege(), user.getStudentId());
        return Map.of(
            "token", token,
            "userInfo", Map.of(
                "id", user.getId(),
                "username", user.getUsername(),
                "realName", user.getRealName(),
                "roleCode", role.getRoleCode(),
                "college", user.getCollege() == null ? "" : user.getCollege(),
                "mustChangePassword", user.getMustChangePassword(),
                "studentId", user.getStudentId() != null ? user.getStudentId() : 0
            )
        );
    }
}
