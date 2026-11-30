-- 智能客服知识库文档管理 —— 数据库升级脚本
-- 适用对象：已按 init.sql 初始化过的库（init.sql 已包含该表，新库无需再执行）
-- 执行方式：mysql -u root -p graduate_archive < upgrade_knowledge_documents.sql
-- 说明：脚本可重复执行，不删除、不修改已有业务数据

USE graduate_archive;

CREATE TABLE IF NOT EXISTS knowledge_documents (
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
