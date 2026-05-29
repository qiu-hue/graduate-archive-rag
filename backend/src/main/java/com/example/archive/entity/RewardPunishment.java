package com.example.archive.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("rewards_punishments")
public class RewardPunishment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long studentId;
    private String type;
    private String name;
    private String level;
    private String issuingUnit;
    private LocalDate issueDate;
    private String remark;
    private LocalDateTime createdAt;
}
