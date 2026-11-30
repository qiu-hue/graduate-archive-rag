-- 毕业生档案管理系统 数据库初始化脚本
-- MySQL 8.0

CREATE DATABASE IF NOT EXISTS graduate_archive
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
USE graduate_archive;

-- 1. 角色表
CREATE TABLE roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name VARCHAR(50) NOT NULL,
    role_code VARCHAR(30) NOT NULL UNIQUE COMMENT 'ADMIN/COUNSELOR/REVIEWER/ARCHIVIST/STUDENT',
    description VARCHAR(200),
    permissions VARCHAR(2000) DEFAULT '[]' COMMENT 'JSON格式权限列表',
    is_preset TINYINT DEFAULT 0 COMMENT '是否预设角色',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '角色表';

-- 2. 用户表
CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(200) NOT NULL COMMENT 'BCrypt加密',
    real_name VARCHAR(50) NOT NULL,
    role_id BIGINT NOT NULL,
    college VARCHAR(50) COMMENT '所属学院',
    student_id BIGINT COMMENT '关联学生ID（毕业生角色）',
    status VARCHAR(20) DEFAULT '正常' COMMENT '正常/锁定/禁用',
    last_login_time DATETIME,
    login_fail_count INT DEFAULT 0,
    lock_until DATETIME COMMENT '锁定截止时间',
    must_change_password TINYINT DEFAULT 1 COMMENT '首次登录强制改密',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_users_student_id (student_id) COMMENT '一个学生只能绑定一个账号',
    FOREIGN KEY (role_id) REFERENCES roles(id)
) COMMENT '用户表';

-- 3. 学生表
CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_no VARCHAR(20) NOT NULL UNIQUE COMMENT '学号',
    name VARCHAR(50) NOT NULL,
    gender VARCHAR(10),
    college VARCHAR(50),
    major VARCHAR(100),
    class_name VARCHAR(50),
    enrollment_year INT,
    graduation_year INT,
    phone VARCHAR(20),
    email VARCHAR(100),
    avatar_path VARCHAR(255),
    archive_status VARCHAR(20) DEFAULT '未归档' COMMENT '未归档/已归档',
    status VARCHAR(20) DEFAULT '正常' COMMENT '正常/已离校/已删除',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME ON UPDATE CURRENT_TIMESTAMP
) COMMENT '学生信息表';

-- 4. 成绩表
CREATE TABLE grades (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    course_name VARCHAR(100) NOT NULL,
    course_code VARCHAR(30) COMMENT '课程代码',
    course_nature VARCHAR(20) COMMENT '必修/选修',
    score VARCHAR(10) NOT NULL COMMENT '百分制或等级制',
    credit DECIMAL(4,1) COMMENT '学分',
    exam_type VARCHAR(20) COMMENT '考试类型',
    academic_year VARCHAR(10),
    term VARCHAR(20),
    semester VARCHAR(20) NOT NULL COMMENT '如2025-2026-1',
    remark VARCHAR(200),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students(id),
    UNIQUE KEY uk_grade (student_id, course_code, exam_type, academic_year, term)
) COMMENT '成绩表';

-- 5. 奖惩记录表
CREATE TABLE rewards_punishments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    type VARCHAR(10) NOT NULL COMMENT '奖励/处分',
    name VARCHAR(100) NOT NULL,
    level VARCHAR(50) NOT NULL,
    issuing_unit VARCHAR(100),
    issue_date DATE,
    remark TEXT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students(id)
) COMMENT '奖惩记录表';

-- 6. 档案材料表
CREATE TABLE archivematerials (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    material_no VARCHAR(50) NOT NULL UNIQUE COMMENT 'MAT-学院-学号-序号',
    student_id BIGINT NOT NULL,
    material_type VARCHAR(30) NOT NULL COMMENT 'GRADUATION_FORM/PHYSICAL_EXAM/INTERNSHIP_REPORT/REWARD_CERT/DISCIPLINE_DOC/OTHER',
    file_path VARCHAR(500),
    file_name VARCHAR(200),
    file_size BIGINT,
    upload_user_id BIGINT,
    review_status VARCHAR(20) DEFAULT '待审核' COMMENT '待审核/初审通过/终审通过/已退回/已归档',
    precheck_flags VARCHAR(200) COMMENT 'JSON: READABLE/FORMAT_MATCH/SIZE_VALID',
    initial_review_user_id BIGINT,
    initial_review_comment TEXT,
    initial_review_time DATETIME,
    final_review_user_id BIGINT,
    final_review_comment TEXT,
    final_review_time DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students(id),

    -- 必需材料唯一约束（仅对GRADUATION_FORM/PHYSICAL_EXAM/INTERNSHIP_REPORT生效）
    required_material_type VARCHAR(50)
      GENERATED ALWAYS AS (
        CASE
          WHEN material_type IN ('GRADUATION_FORM','PHYSICAL_EXAM','INTERNSHIP_REPORT')
          THEN material_type
          ELSE NULL
        END
      ) STORED,
    UNIQUE KEY uk_required_material (student_id, required_material_type)
) COMMENT '档案材料表';

-- 7. 转递记录表
CREATE TABLE transferrecords (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transfer_no VARCHAR(50) NOT NULL UNIQUE,
    student_id BIGINT NOT NULL,
    applicant_id BIGINT NOT NULL,
    receiver_unit VARCHAR(200) NOT NULL,
    receiver_address VARCHAR(200),
    receiver_contact VARCHAR(50),
    receiver_phone VARCHAR(20),
    proof_file_path VARCHAR(500),
    status VARCHAR(20) DEFAULT '待审核' COMMENT '待审核/审核通过/整理中/已寄出/已签收/已退回',
    review_user_id BIGINT,
    express_company VARCHAR(50),
    express_no VARCHAR(50),
    ship_date DATETIME,
    receive_date DATETIME,
    receiver_sign VARCHAR(50) COMMENT '签收人',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (student_id) REFERENCES students(id)
) COMMENT '转递记录表';

-- 8. 查阅申请表
CREATE TABLE access_requests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    applicant_id BIGINT NOT NULL,
    target_student_id BIGINT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    status VARCHAR(20) DEFAULT '待审核' COMMENT '待审核/已通过/已拒绝/已过期',
    access_expire_time DATETIME,
    review_user_id BIGINT,
    review_comment VARCHAR(200),
    review_time DATETIME,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (applicant_id) REFERENCES users(id),
    FOREIGN KEY (target_student_id) REFERENCES students(id)
) COMMENT '档案查阅申请表';

-- 9. 查询历史表
CREATE TABLE queryhistory (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    username VARCHAR(50),
    query_condition VARCHAR(500),
    result_count INT,
    ip_address VARCHAR(50),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '查询历史表';

-- 10. 系统日志表
CREATE TABLE system_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT,
    username VARCHAR(50) COMMENT '冗余，用户删除后仍可追溯',
    operation_type VARCHAR(30) NOT NULL COMMENT 'CREATE/UPDATE/DELETE/REVIEW/IMPORT/EXPORT/LOGIN/TRANSFER_STATUS_CHANGE',
    operation_module VARCHAR(30) NOT NULL COMMENT 'STUDENT/MATERIAL/TRANSFER/USER/ROLE/SYSTEM',
    operation_detail VARCHAR(1000) COMMENT 'JSON格式关键数据',
    ip_address VARCHAR(50),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '系统操作日志表';

-- 11. 系统通知表
CREATE TABLE notifications (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    content VARCHAR(500),
    type VARCHAR(30) COMMENT 'MATERIAL_RETURN/TRANSFER_APPROVE/TRANSFER_RETURN/ACCESS_APPROVE',
    related_id BIGINT COMMENT '关联业务ID',
    is_read TINYINT DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '系统通知表';

-- 12. 智能客服知识文档表
CREATE TABLE knowledge_documents (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(200) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size BIGINT NOT NULL,
    content_text LONGTEXT NOT NULL COMMENT 'PDF提取的纯文本，供RAG切片检索',
    roles VARCHAR(200) NOT NULL DEFAULT 'ALL' COMMENT 'ALL或逗号分隔的角色编码',
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED' COMMENT 'ENABLED/DISABLED',
    effective_at DATETIME NULL COMMENT '为空表示立即生效',
    expires_at DATETIME NULL COMMENT '为空表示长期有效',
    upload_user_id BIGINT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME ON UPDATE CURRENT_TIMESTAMP,
    KEY idx_knowledge_status (status),
    KEY idx_knowledge_expiry (effective_at, expires_at)
) COMMENT '智能客服知识文档表';

-- ============ 预设数据 ============

INSERT INTO roles (role_name, role_code, description, permissions, is_preset) VALUES
('教务处管理员', 'ADMIN', '管理全校毕业生基础信息', '["student:view","student:import","user:manage","log:view","search:all","dashboard:admin"]', 1),
('辅导员', 'COUNSELOR', '录入成绩/奖惩，上传本学院材料', '["student:view:college","grade:import","reward:manage","material:upload","material:view:college","search:college","dashboard:counselor"]', 1),
('学院审核人员', 'REVIEWER', '审核本学院材料完整性与规范性（初审）', '["student:view:college","material:review:initial","material:view:college","search:college","dashboard:reviewer"]', 1),
('档案馆工作人员', 'ARCHIVIST', '终审材料，管理调档转递', '["student:view:all","material:review:final","material:view:all","transfer:manage","search:all","dashboard:archivist"]', 1),
('毕业生', 'STUDENT', '查看本人档案，提交调档', '["student:view:self","transfer:apply","transfer:view:self","search:self","dashboard:student"]', 1);

-- 测试用户（密码: 123456 的BCrypt密文）
INSERT INTO users (username, password, real_name, role_id, college, must_change_password) VALUES
('admin', '$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC', '王建国', 1, '', 0),
('counselor1', '$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC', '李辅导员', 2, '计算机学院', 0),
('reviewer1', '$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC', '张审核', 3, '计算机学院', 0),
('archivist1', '$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC', '刘馆长', 4, '', 0),
('student1', '$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC', '张同学', 5, '计算机学院', 0);

-- 测试学生数据
INSERT INTO students (student_no, name, gender, college, major, class_name, enrollment_year, graduation_year, phone, email, archive_status, status) VALUES
('20210001', '张三', '男', '计算机学院', '软件工程', '软件2101', 2021, 2025, '13800001001', 'zhangsan@university.edu.cn', '已归档', '正常'),
('20210002', '李四', '女', '数学学院', '应用数学', '应数2101', 2021, 2025, '13800001002', 'lisi@university.edu.cn', '未归档', '正常'),
('20210003', '王五', '男', '物理学院', '物理学', '物理2102', 2021, 2025, '13800001003', 'wangwu@university.edu.cn', '未归档', '正常'),
('20210005', '孙七', '女', '计算机学院', '汉语言文学', '汉语言2101', 2021, 2025, '13800001005', 'sunqi@university.edu.cn', '已归档', '正常');

UPDATE users SET student_id = 4 WHERE username = 'student1';

-- 示例归档材料（用于保证已归档学生的档案袋中有材料记录）
INSERT INTO archivematerials
(material_no, student_id, material_type, file_path, file_name, file_size, upload_user_id, review_status, precheck_flags, initial_review_user_id, initial_review_comment, initial_review_time, final_review_user_id, final_review_comment, final_review_time)
VALUES
('MAT-20210001-001', 1, 'GRADUATION_FORM', './upload-dir/demo/20210001-graduation-form.pdf', '张三-毕业生登记表.pdf', 256000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()),
('MAT-20210001-002', 1, 'PHYSICAL_EXAM', './upload-dir/demo/20210001-physical-exam.pdf', '张三-体检表.pdf', 180000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()),
('MAT-20210001-003', 1, 'INTERNSHIP_REPORT', './upload-dir/demo/20210001-internship-report.pdf', '张三-实习报告.pdf', 512000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()),
('MAT-20210005-001', 4, 'GRADUATION_FORM', './upload-dir/demo/20210005-graduation-form.pdf', '孙七-毕业生登记表.pdf', 248000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()),
('MAT-20210005-002', 4, 'PHYSICAL_EXAM', './upload-dir/demo/20210005-physical-exam.pdf', '孙七-体检表.pdf', 176000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW()),
('MAT-20210005-003', 4, 'INTERNSHIP_REPORT', './upload-dir/demo/20210005-internship-report.pdf', '孙七-实习报告.pdf', 488000, 2, '已归档', 'READABLE,FORMAT_MATCH,SIZE_VALID', 3, '初审通过', NOW(), 4, '终审通过', NOW());
