-- 毕业生自助注册功能 —— 数据库升级脚本
-- 适用对象：已按 init.sql 初始化过的库（init.sql 已包含该索引，新库无需再执行）
-- 执行方式：mysql -u root -p graduate_archive < upgrade_registration.sql
-- 说明：脚本可重复执行

USE graduate_archive;

-- 一个学生档案只能绑定一个系统账号，从数据库层防止重复注册
SET @idx_exists := (
    SELECT COUNT(*)
    FROM information_schema.statistics
    WHERE table_schema = DATABASE()
      AND table_name = 'users'
      AND index_name = 'uk_users_student_id'
);

SET @ddl := IF(@idx_exists = 0,
    'ALTER TABLE users ADD UNIQUE KEY uk_users_student_id (student_id)',
    'SELECT ''uk_users_student_id 已存在，跳过'' AS message');

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
