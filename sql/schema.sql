-- ============================================================
-- 基于 Spring Boot 的校园学生请假管理系统 数据库脚本
-- MySQL 5.7+ / 8.0
-- ============================================================

CREATE DATABASE IF NOT EXISTS `campus_leave`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE `campus_leave`;

-- 用户表
CREATE TABLE IF NOT EXISTS `sys_user` (
    `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `username`    varchar(50) NOT NULL COMMENT '用户名',
    `password`    varchar(100) NOT NULL COMMENT 'BCrypt 密码',
    `email`       varchar(100) DEFAULT NULL COMMENT '邮箱',
    `phone`       varchar(255) DEFAULT NULL COMMENT '手机号（AES 密文）',
    `phone_hash`  varchar(64)  DEFAULT NULL COMMENT '手机号 SHA-256 哈希，用于精确查询',
    `status`      tinyint      NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    `real_name`   varchar(50)  DEFAULT NULL COMMENT '真实姓名',
    `role`        varchar(20)  NOT NULL DEFAULT 'student' COMMENT 'admin/student',
    `gender`      varchar(4)   DEFAULT NULL COMMENT '性别',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time` datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`),
    KEY `idx_phone_hash` (`phone_hash`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='用户表';

-- 验证码表（邮箱找回密码、手机号验证码登录）
CREATE TABLE IF NOT EXISTS `verify_code` (
    `id`          bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `target`      varchar(120) NOT NULL COMMENT '邮箱或手机号哈希',
    `scene`       varchar(30)  NOT NULL COMMENT 'RESET_PASSWORD/LOGIN',
    `code`        varchar(100) NOT NULL COMMENT '验证码哈希（BCrypt）',
    `expire_time` datetime     NOT NULL COMMENT '过期时间',
    `used`        tinyint      NOT NULL DEFAULT 0 COMMENT '0未使用 1已使用',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_target_scene` (`target`, `scene`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='验证码表';

-- 请假申请表
CREATE TABLE IF NOT EXISTS `leave_application` (
    `id`            bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `user_id`       bigint      NOT NULL COMMENT '学生用户ID',
    `leave_type`    varchar(20) NOT NULL COMMENT '病假/事假/公假',
    `start_time`    varchar(40) NOT NULL COMMENT '请假开始时间',
    `end_time`      varchar(40) NOT NULL COMMENT '请假结束时间',
    `reason`        text        NOT NULL COMMENT '请假事由',
    `status`        varchar(20) NOT NULL DEFAULT 'WAIT_AI' COMMENT 'WAIT_AI/AI_RUNNING/NEED_MATERIAL/WAIT_HUMAN/PASS/REJECT',
    `ai_report`     longtext     DEFAULT NULL COMMENT 'AI 预检评估报告（Markdown）',
    `checkpoint_id` varchar(100) DEFAULT NULL COMMENT '工作流检查点标识',
    `admin_opinion` varchar(500) DEFAULT NULL COMMENT '审核意见',
    `review_time`   datetime     DEFAULT NULL COMMENT '审核时间',
    `create_time`   datetime     DEFAULT CURRENT_TIMESTAMP,
    `update_time`   datetime     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_leave_type` (`leave_type`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='学生请假申请表';

-- 请假证明材料表
CREATE TABLE IF NOT EXISTS `leave_file` (
    `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `leave_id`    bigint       NOT NULL COMMENT '关联请假单ID',
    `file_name`   varchar(255) NOT NULL COMMENT '原始文件名',
    `file_url`    varchar(500) NOT NULL COMMENT '文件访问地址',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_leave_id` (`leave_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='请假证明材料表';

-- Agent 执行日志表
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

-- 知识库文档表
CREATE TABLE IF NOT EXISTS `knowledge_doc` (
    `id`          bigint       NOT NULL AUTO_INCREMENT,
    `doc_name`    varchar(200) NOT NULL COMMENT '文档名称',
    `file_url`    varchar(500) NOT NULL COMMENT '文件访问地址',
    `doc_content` longtext COMMENT '文档解析后文本内容',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='知识库文档表';

-- 工作流检查点表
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

-- ============================================================
-- 初始化数据（密码均为 123456）
-- ============================================================
INSERT IGNORE INTO `sys_user`
(`id`, `username`, `password`, `email`, `phone`, `status`, `real_name`, `role`, `gender`, `create_time`, `update_time`)
VALUES
(1, 'admin', '$2b$10$TXPhjXVV4KteJfHRyy50xe1m4oG0zP1fi18AQNvNqKbi5VID3o5oa',
 'admin@campus.edu.cn', '13900000001', 1, '张老师', 'admin', '女', NOW(), NOW()),
(2, '20234601', '$2b$10$TXPhjXVV4KteJfHRyy50xe1m4oG0zP1fi18AQNvNqKbi5VID3o5oa',
 '20234601@campus.edu.cn', '13800000001', 1, '薛景瑞', 'student', '男', NOW(), NOW());

INSERT IGNORE INTO `leave_application`
(`id`, `user_id`, `leave_type`, `start_time`, `end_time`, `reason`, `status`, `admin_opinion`, `review_time`, `create_time`, `update_time`)
VALUES
(1, 2, '病假', '2026-12-16 08:00', '2026-12-18 18:00',
 '感冒发热，校医院建议休息三天，附校医院诊断证明。',
 'PASS', '证明材料齐全，同意请假，注意休息。', '2026-12-15 16:30:00', '2026-12-15 09:12:00', '2026-12-15 16:30:00'),
(2, 2, '事假', '2026-12-23 09:00', '2026-12-23 18:00',
 '家中临时有事，需返回家中处理，当天往返。',
 'WAIT_HUMAN', NULL, NULL, '2026-12-19 10:05:00', '2026-12-19 10:05:00'),
(3, 2, '公假', '2026-12-10 13:00', '2026-12-10 18:00',
 '代表学院参加省级大学生程序设计竞赛，需请假半天。',
 'REJECT', '缺少竞赛通知与学院盖章证明，请补充材料后重新提交。', '2026-12-09 15:20:00', '2026-12-09 11:40:00', '2026-12-09 15:20:00');
