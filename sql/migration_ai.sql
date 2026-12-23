-- ============================================================
-- AI 预检功能增量迁移脚本（可重复执行）
-- 适用于已存在 campus_leave 库的旧版本升级
-- ============================================================
USE `campus_leave`;

-- 1. leave_application 增加 AI 报告与检查点字段
SET @exist = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'leave_application' AND COLUMN_NAME = 'ai_report');
SET @sql = IF(@exist = 0,
    'ALTER TABLE `leave_application` ADD COLUMN `ai_report` longtext COMMENT ''AI 预检评估报告（Markdown）''',
    'SELECT "ai_report 已存在"');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @exist = (SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'leave_application' AND COLUMN_NAME = 'checkpoint_id');
SET @sql = IF(@exist = 0,
    'ALTER TABLE `leave_application` ADD COLUMN `checkpoint_id` varchar(100) COMMENT ''工作流检查点标识''',
    'SELECT "checkpoint_id 已存在"');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

ALTER TABLE `leave_application`
    MODIFY COLUMN `status` varchar(20) NOT NULL DEFAULT 'WAIT_AI'
    COMMENT 'WAIT_AI/AI_RUNNING/NEED_MATERIAL/WAIT_HUMAN/PASS/REJECT';

-- 2. 旧状态兼容映射
UPDATE `leave_application` SET `status` = 'PASS' WHERE `status` = 'APPROVED';
UPDATE `leave_application` SET `status` = 'REJECT' WHERE `status` = 'REJECTED';
UPDATE `leave_application` SET `status` = 'WAIT_HUMAN' WHERE `status` = 'PENDING';

-- 3. Agent 执行日志表
CREATE TABLE IF NOT EXISTS `agent_log` (
    `id`             bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `leave_id`       bigint      NOT NULL COMMENT '关联请假单ID',
    `agent_name`     varchar(50) NOT NULL COMMENT 'Supervisor/ConsultAgent/MaterialCheckAgent/RiskEvalAgent',
    `output_content` longtext COMMENT 'Agent 输出内容',
    `step`           int         DEFAULT NULL COMMENT '执行步骤序号',
    `create_time`    datetime    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_leave_id` (`leave_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='Agent 执行日志表';

-- 4. 知识库文档表
CREATE TABLE IF NOT EXISTS `knowledge_doc` (
    `id`          bigint       NOT NULL AUTO_INCREMENT,
    `doc_name`    varchar(200) NOT NULL COMMENT '文档名称',
    `file_url`    varchar(500) NOT NULL COMMENT '文件访问地址',
    `doc_content` longtext COMMENT '文档解析后文本内容',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='知识库文档表';

-- 5. 工作流检查点表
CREATE TABLE IF NOT EXISTS `workflow_checkpoint` (
    `id`            bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `leave_id`      bigint       NOT NULL COMMENT '关联请假单ID',
    `checkpoint_id` varchar(100) NOT NULL COMMENT '检查点唯一标识',
    `state_name`    varchar(50)  NOT NULL COMMENT '工作流状态名称',
    `step_number`   int          DEFAULT 0 COMMENT '步骤序号',
    `state_data`    longtext COMMENT '序列化的上下文状态JSON',
    `create_time`   datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time`   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_leave_id` (`leave_id`),
    KEY `idx_checkpoint_id` (`checkpoint_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='工作流检查点表';
