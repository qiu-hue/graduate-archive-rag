-- MySQL dump 10.13  Distrib 8.0.42, for Win64 (x86_64)
--
-- Host: localhost    Database: graduate_archive
-- ------------------------------------------------------
-- Server version	8.0.42

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `access_requests`
--

DROP TABLE IF EXISTS `access_requests`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `access_requests` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `applicant_id` bigint NOT NULL,
  `target_student_id` bigint NOT NULL,
  `reason` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '待审核' COMMENT '待审核/已通过/已拒绝/已过期',
  `access_expire_time` datetime DEFAULT NULL,
  `review_user_id` bigint DEFAULT NULL,
  `review_comment` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `review_time` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `applicant_id` (`applicant_id`),
  KEY `target_student_id` (`target_student_id`),
  CONSTRAINT `access_requests_ibfk_1` FOREIGN KEY (`applicant_id`) REFERENCES `users` (`id`),
  CONSTRAINT `access_requests_ibfk_2` FOREIGN KEY (`target_student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='档案查阅申请表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `access_requests`
--

LOCK TABLES `access_requests` WRITE;
/*!40000 ALTER TABLE `access_requests` DISABLE KEYS */;
/*!40000 ALTER TABLE `access_requests` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `archivematerials`
--

DROP TABLE IF EXISTS `archivematerials`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `archivematerials` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `material_no` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'MAT-学院-学号-序号',
  `student_id` bigint NOT NULL,
  `material_type` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'GRADUATION_FORM/PHYSICAL_EXAM/INTERNSHIP_REPORT/REWARD_CERT/DISCIPLINE_DOC/OTHER',
  `file_path` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `file_name` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `file_size` bigint DEFAULT NULL,
  `upload_user_id` bigint DEFAULT NULL,
  `review_status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '待审核' COMMENT '待审核/初审通过/终审通过/已退回/已归档',
  `precheck_flags` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'JSON: READABLE/FORMAT_MATCH/SIZE_VALID',
  `initial_review_user_id` bigint DEFAULT NULL,
  `initial_review_comment` text COLLATE utf8mb4_unicode_ci,
  `initial_review_time` datetime DEFAULT NULL,
  `final_review_user_id` bigint DEFAULT NULL,
  `final_review_comment` text COLLATE utf8mb4_unicode_ci,
  `final_review_time` datetime DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  `required_material_type` varchar(50) COLLATE utf8mb4_unicode_ci GENERATED ALWAYS AS ((case when (`material_type` in (_utf8mb4'GRADUATION_FORM',_utf8mb4'PHYSICAL_EXAM',_utf8mb4'INTERNSHIP_REPORT')) then `material_type` else NULL end)) STORED,
  PRIMARY KEY (`id`),
  UNIQUE KEY `material_no` (`material_no`),
  UNIQUE KEY `uk_required_material` (`student_id`,`required_material_type`),
  CONSTRAINT `archivematerials_ibfk_1` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='档案材料表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `archivematerials`
--

LOCK TABLES `archivematerials` WRITE;
/*!40000 ALTER TABLE `archivematerials` DISABLE KEYS */;
/*!40000 ALTER TABLE `archivematerials` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `grades`
--

DROP TABLE IF EXISTS `grades`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `grades` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `student_id` bigint NOT NULL,
  `course_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `course_code` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '课程代码',
  `course_nature` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '必修/选修',
  `score` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '百分制或等级制',
  `credit` decimal(4,1) DEFAULT NULL COMMENT '学分',
  `exam_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '考试类型',
  `academic_year` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `term` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `semester` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '如2025-2026-1',
  `remark` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_grade` (`student_id`,`course_code`,`exam_type`,`academic_year`,`term`),
  CONSTRAINT `grades_ibfk_1` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='成绩表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `grades`
--

LOCK TABLES `grades` WRITE;
/*!40000 ALTER TABLE `grades` DISABLE KEYS */;
/*!40000 ALTER TABLE `grades` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `notifications`
--

DROP TABLE IF EXISTS `notifications`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notifications` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `title` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `content` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `type` varchar(30) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'MATERIAL_RETURN/TRANSFER_APPROVE/TRANSFER_RETURN/ACCESS_APPROVE',
  `related_id` bigint DEFAULT NULL COMMENT '关联业务ID',
  `is_read` tinyint DEFAULT '0',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统通知表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `notifications`
--

LOCK TABLES `notifications` WRITE;
/*!40000 ALTER TABLE `notifications` DISABLE KEYS */;
/*!40000 ALTER TABLE `notifications` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `queryhistory`
--

DROP TABLE IF EXISTS `queryhistory`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `queryhistory` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint NOT NULL,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `query_condition` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `result_count` int DEFAULT NULL,
  `ip_address` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='查询历史表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `queryhistory`
--

LOCK TABLES `queryhistory` WRITE;
/*!40000 ALTER TABLE `queryhistory` DISABLE KEYS */;
/*!40000 ALTER TABLE `queryhistory` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `rewards_punishments`
--

DROP TABLE IF EXISTS `rewards_punishments`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `rewards_punishments` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `student_id` bigint NOT NULL,
  `type` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '奖励/处分',
  `name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL,
  `level` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `issuing_unit` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `issue_date` date DEFAULT NULL,
  `remark` text COLLATE utf8mb4_unicode_ci,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `student_id` (`student_id`),
  CONSTRAINT `rewards_punishments_ibfk_1` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='奖惩记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `rewards_punishments`
--

LOCK TABLES `rewards_punishments` WRITE;
/*!40000 ALTER TABLE `rewards_punishments` DISABLE KEYS */;
/*!40000 ALTER TABLE `rewards_punishments` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `roles`
--

DROP TABLE IF EXISTS `roles`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `role_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role_code` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'ADMIN/COUNSELOR/REVIEWER/ARCHIVIST/STUDENT',
  `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `permissions` varchar(2000) COLLATE utf8mb4_unicode_ci DEFAULT '[]' COMMENT 'JSON格式权限列表',
  `is_preset` tinyint DEFAULT '0' COMMENT '是否预设角色',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `role_code` (`role_code`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `roles`
--

LOCK TABLES `roles` WRITE;
/*!40000 ALTER TABLE `roles` DISABLE KEYS */;
INSERT INTO `roles` VALUES (1,'教务处管理员','ADMIN','管理全校毕业生基础信息','[\"student:view\",\"student:import\",\"user:manage\",\"log:view\",\"search:all\",\"dashboard:admin\"]',1,'2026-06-05 16:54:30'),(2,'辅导员','COUNSELOR','录入成绩/奖惩，上传本学院材料','[\"student:view:college\",\"grade:import\",\"reward:manage\",\"material:upload\",\"material:view:college\",\"search:college\",\"dashboard:counselor\"]',1,'2026-06-05 16:54:30'),(3,'学院审核人员','REVIEWER','审核本学院材料完整性与规范性（初审）','[\"student:view:college\",\"material:review:initial\",\"material:view:college\",\"search:college\",\"dashboard:reviewer\"]',1,'2026-06-05 16:54:30'),(4,'档案馆工作人员','ARCHIVIST','终审材料，管理调档转递','[\"student:view:all\",\"material:review:final\",\"material:view:all\",\"transfer:manage\",\"search:all\",\"dashboard:archivist\"]',1,'2026-06-05 16:54:30'),(5,'毕业生','STUDENT','查看本人档案，提交调档','[\"student:view:self\",\"transfer:apply\",\"transfer:view:self\",\"search:self\",\"dashboard:student\"]',1,'2026-06-05 16:54:30');
/*!40000 ALTER TABLE `roles` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `students`
--

DROP TABLE IF EXISTS `students`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `students` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `student_no` varchar(20) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '学号',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `gender` varchar(10) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `college` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `major` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `class_name` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `enrollment_year` int DEFAULT NULL,
  `graduation_year` int DEFAULT NULL,
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `archive_status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '未归档' COMMENT '未归档/已归档',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '正常' COMMENT '正常/已离校/已删除',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `student_no` (`student_no`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='学生信息表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `students`
--

LOCK TABLES `students` WRITE;
/*!40000 ALTER TABLE `students` DISABLE KEYS */;
/*!40000 ALTER TABLE `students` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `system_logs`
--

DROP TABLE IF EXISTS `system_logs`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `system_logs` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `user_id` bigint DEFAULT NULL,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '冗余，用户删除后仍可追溯',
  `operation_type` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'CREATE/UPDATE/DELETE/REVIEW/IMPORT/EXPORT/LOGIN/TRANSFER_STATUS_CHANGE',
  `operation_module` varchar(30) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'STUDENT/MATERIAL/TRANSFER/USER/ROLE/SYSTEM',
  `operation_detail` varchar(1000) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'JSON格式关键数据',
  `ip_address` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统操作日志表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `system_logs`
--

LOCK TABLES `system_logs` WRITE;
/*!40000 ALTER TABLE `system_logs` DISABLE KEYS */;
INSERT INTO `system_logs` VALUES (1,1,'admin','LOGIN','SYSTEM','用户登录成功',NULL,'2026-06-24 15:58:30');
/*!40000 ALTER TABLE `system_logs` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `transferrecords`
--

DROP TABLE IF EXISTS `transferrecords`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `transferrecords` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `transfer_no` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `student_id` bigint NOT NULL,
  `applicant_id` bigint NOT NULL,
  `receiver_unit` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL,
  `receiver_address` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `receiver_contact` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `receiver_phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `proof_file_path` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '待审核' COMMENT '待审核/审核通过/整理中/已寄出/已签收/已退回',
  `review_user_id` bigint DEFAULT NULL,
  `express_company` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `express_no` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `ship_date` datetime DEFAULT NULL,
  `receive_date` datetime DEFAULT NULL,
  `receiver_sign` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '签收人',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `transfer_no` (`transfer_no`),
  KEY `student_id` (`student_id`),
  CONSTRAINT `transferrecords_ibfk_1` FOREIGN KEY (`student_id`) REFERENCES `students` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='转递记录表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `transferrecords`
--

LOCK TABLES `transferrecords` WRITE;
/*!40000 ALTER TABLE `transferrecords` DISABLE KEYS */;
/*!40000 ALTER TABLE `transferrecords` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `password` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'BCrypt加密',
  `real_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL,
  `role_id` bigint NOT NULL,
  `college` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '所属学院',
  `student_id` bigint DEFAULT NULL COMMENT '关联学生ID（毕业生角色）',
  `status` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT '正常' COMMENT '正常/锁定/禁用',
  `last_login_time` datetime DEFAULT NULL,
  `login_fail_count` int DEFAULT '0',
  `lock_until` datetime DEFAULT NULL COMMENT '锁定截止时间',
  `must_change_password` tinyint DEFAULT '1' COMMENT '首次登录强制改密',
  `created_at` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` datetime DEFAULT NULL ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `username` (`username`),
  KEY `role_id` (`role_id`),
  CONSTRAINT `users_ibfk_1` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=14 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `users`
--

LOCK TABLES `users` WRITE;
/*!40000 ALTER TABLE `users` DISABLE KEYS */;
INSERT INTO `users` VALUES (1,'admin','$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC','教务处管理员',1,'',NULL,'正常','2026-06-24 15:58:30',0,NULL,0,'2026-06-05 16:54:30','2026-06-24 16:01:55'),(2,'counselor1','$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC','计算机学院辅导员',2,'计算机学院',NULL,'正常','2026-06-24 15:12:25',0,NULL,0,'2026-06-05 16:54:30','2026-06-24 15:54:34'),(3,'reviewer1','$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC','计算机学院审核',3,'计算机学院',NULL,'正常','2026-06-24 15:12:49',0,NULL,0,'2026-06-05 16:54:30','2026-06-24 15:54:36'),(4,'archivist1','$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC','档案馆工作人员',4,'',NULL,'正常',NULL,0,NULL,0,'2026-06-05 16:54:30','2026-06-24 16:01:55'),(5,'student1','$2b$12$8taG0I8jeKH/j3TOJRFazOuqmDYWEl/VeJqGk9yfgKsnGwVk8JWiC','张同学',5,'计算机学院',NULL,'正常',NULL,0,NULL,0,'2026-06-05 16:54:30','2026-06-24 15:52:37'),(6,'counselor2','$2b$12$.GlP6q7il4bpACCX4cN9GuGq6djDYUF3MqS9RoM0ljyoJJqsBBC7O','数学学院辅导员',2,'数学学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 15:56:27','2026-06-24 15:57:07'),(7,'counselor3','$2b$12$.GlP6q7il4bpACCX4cN9GuGq6djDYUF3MqS9RoM0ljyoJJqsBBC7O','物理学院辅导员',2,'物理学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 15:56:27','2026-06-24 15:57:10'),(8,'reviewer2','$2b$12$.GlP6q7il4bpACCX4cN9GuGq6djDYUF3MqS9RoM0ljyoJJqsBBC7O','数学学院审核',3,'数学学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 15:56:27','2026-06-24 15:57:16'),(9,'reviewer3','$2b$12$.GlP6q7il4bpACCX4cN9GuGq6djDYUF3MqS9RoM0ljyoJJqsBBC7O','物理学院审核',3,'物理学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 15:56:27','2026-06-24 15:57:12'),(10,'counselor4','$2b$12$9zWu80Cb1WAX9wj/h/nRa.xW1ZGIhLcHnlQQxo3KA2yM9WXjaWhye','文学院辅导员',2,'文学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 16:01:10','2026-06-24 16:01:55'),(11,'counselor5','$2b$12$9zWu80Cb1WAX9wj/h/nRa.xW1ZGIhLcHnlQQxo3KA2yM9WXjaWhye','化学学院辅导员',2,'化学学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 16:01:10','2026-06-24 16:01:55'),(12,'reviewer4','$2b$12$9zWu80Cb1WAX9wj/h/nRa.xW1ZGIhLcHnlQQxo3KA2yM9WXjaWhye','文学院审核',3,'文学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 16:01:10','2026-06-24 16:01:55'),(13,'reviewer5','$2b$12$9zWu80Cb1WAX9wj/h/nRa.xW1ZGIhLcHnlQQxo3KA2yM9WXjaWhye','化学学院审核',3,'化学学院',NULL,'正常',NULL,0,NULL,0,'2026-06-24 16:01:10','2026-06-24 16:01:55');
/*!40000 ALTER TABLE `users` ENABLE KEYS */;
UNLOCK TABLES;
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-06-24 16:02:00
