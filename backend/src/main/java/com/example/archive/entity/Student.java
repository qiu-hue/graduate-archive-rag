package com.example.archive.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("students")
public class Student {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String studentNo;
    private String name;
    private String gender;
    private String college;
    private String major;
    private String className;
    private Integer enrollmentYear;
    private Integer graduationYear;
    private String phone;
    private String email;
    private String avatarPath;
    private String archiveStatus;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
