package com.example.archive.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.archive.common.BusinessException;
import com.example.archive.common.ResultCode;
import com.example.archive.entity.Student;
import com.example.archive.mapper.StudentMapper;
import com.example.archive.mapper.TransferRecordMapper;
import com.example.archive.mapper.GradeMapper;
import com.example.archive.entity.User;
import com.example.archive.mapper.ArchiveMaterialMapper;
import com.example.archive.mapper.RoleMapper;
import com.example.archive.mapper.UserMapper;
import com.example.archive.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentMapper studentMapper;
    private final GradeMapper gradeMapper;
    private final ArchiveMaterialMapper materialMapper;
    private final TransferRecordMapper transferMapper;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final PasswordEncoder passwordEncoder;

    public Page<Student> page(int page, int size, String name, String studentNo, String college, String status) {
        LambdaQueryWrapper<Student> w = new LambdaQueryWrapper<>();
        w.ne(Student::getStatus, "已删除");
        if (StringUtils.hasText(name)) w.like(Student::getName, name);
        if (StringUtils.hasText(studentNo)) w.like(Student::getStudentNo, studentNo);
        if (StringUtils.hasText(college)) w.eq(Student::getCollege, college);
        if (StringUtils.hasText(status)) w.eq(Student::getStatus, status);

        String currentRole = SecurityUtils.getCurrentRole();
        if ("COUNSELOR".equals(currentRole) || "REVIEWER".equals(currentRole)) {
            String userCollege = SecurityUtils.getCurrentCollege();
            if (StringUtils.hasText(userCollege)) w.eq(Student::getCollege, userCollege);
        }

        w.orderByDesc(Student::getCreatedAt);
        return studentMapper.selectPage(new Page<>(page, size), w);
    }

    public Student getById(Long id) {
        Student s = studentMapper.selectById(id);
        if (s == null) throw new BusinessException(ResultCode.NOT_FOUND, "学生不存在");
        return s;
    }

    public void create(Student student) {
        studentMapper.insert(student);
        // 自动创建学生登录账号
        User user = new User();
        user.setUsername(student.getStudentNo());
        user.setPassword(passwordEncoder.encode("1"));
        user.setRealName(student.getName());
        user.setRoleId(5L); // STUDENT 角色 ID
        user.setCollege(student.getCollege());
        user.setStudentId(student.getId());
        user.setMustChangePassword(false);
        user.setStatus("正常");
        userMapper.insert(user);
    }

    public void delete(Long id) {
        Student s = getById(id);
        boolean hasGrades = gradeMapper.selectCount(new LambdaQueryWrapper<com.example.archive.entity.Grade>().eq(com.example.archive.entity.Grade::getStudentId, id)) > 0;
        boolean hasMaterials = materialMapper.selectCount(new LambdaQueryWrapper<com.example.archive.entity.ArchiveMaterial>().eq(com.example.archive.entity.ArchiveMaterial::getStudentId, id)) > 0;
        boolean hasTransfers = transferMapper.selectCount(new LambdaQueryWrapper<com.example.archive.entity.TransferRecord>().eq(com.example.archive.entity.TransferRecord::getStudentId, id)) > 0;

        if (hasGrades || hasMaterials || hasTransfers) {
            s.setStatus("已离校");
        } else {
            s.setStatus("已删除");
        }
        studentMapper.updateById(s);
    }
}
