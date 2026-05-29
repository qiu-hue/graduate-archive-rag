package com.example.archive.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@TableName("grades")
public class Grade {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String courseName;
    private String courseCode;
    private String courseNature;
    private String score;
    private Double credit;
    private String examType;
    private String academicYear;
    private String term;
    private String semester;
    private String remark;
    private LocalDateTime createdAt;
}
