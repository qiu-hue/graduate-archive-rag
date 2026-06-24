package com.example.archive.common;

import java.util.Map;
import java.util.Set;

public final class AppConstants {

    private AppConstants() {
    }

    public static final class Role {
        public static final String ADMIN = "ADMIN";
        public static final String COUNSELOR = "COUNSELOR";
        public static final String REVIEWER = "REVIEWER";
        public static final String ARCHIVIST = "ARCHIVIST";
        public static final String STUDENT = "STUDENT";

        private Role() {
        }
    }

    public static final class UserStatus {
        public static final String NORMAL = "正常";
        public static final String DISABLED = "禁用";

        private UserStatus() {
        }
    }

    public static final class StudentStatus {
        public static final String NORMAL = "正常";
        public static final String GRADUATED = "已离校";
        public static final String DELETED = "已删除";

        private StudentStatus() {
        }
    }

    public static final class ArchiveStatus {
        public static final String NOT_ARCHIVED = "未归档";
        public static final String ARCHIVED = "已归档";

        private ArchiveStatus() {
        }
    }

    public static final class ReviewStatus {
        public static final String PENDING = "待审核";
        public static final String INITIAL_PASSED = "初审通过";
        public static final String FINAL_PASSED = "终审通过";
        public static final String RETURNED = "已退回";
        public static final String ARCHIVED = "已归档";

        private ReviewStatus() {
        }
    }

    public static final class TransferStatus {
        public static final String PENDING = "待审核";
        public static final String APPROVED = "审核通过";
        public static final String ORGANIZING = "整理中";
        public static final String SHIPPED = "已寄出";
        public static final String RECEIVED = "已签收";
        public static final String RETURNED = "已退回";

        private TransferStatus() {
        }
    }

    public static final class MaterialType {
        public static final String GRADUATION_FORM = "GRADUATION_FORM";
        public static final String PHYSICAL_EXAM = "PHYSICAL_EXAM";
        public static final String INTERNSHIP_REPORT = "INTERNSHIP_REPORT";
        public static final String GRADE_REPORT = "GRADE_REPORT";
        public static final String REWARD_CERT = "REWARD_CERT";
        public static final String DISCIPLINE_DOC = "DISCIPLINE_DOC";
        public static final String OTHER = "OTHER";

        public static final Set<String> REQUIRED_ARCHIVE_TYPES = Set.of(
                GRADUATION_FORM,
                PHYSICAL_EXAM,
                INTERNSHIP_REPORT,
                GRADE_REPORT
        );

        public static final Map<String, String> LABELS = Map.of(
                GRADUATION_FORM, "毕业生登记表",
                PHYSICAL_EXAM, "体检表",
                INTERNSHIP_REPORT, "实习报告",
                GRADE_REPORT, "成绩单",
                REWARD_CERT, "奖励证书",
                DISCIPLINE_DOC, "处分文件",
                OTHER, "其他材料"
        );

        private MaterialType() {
        }
    }
}
