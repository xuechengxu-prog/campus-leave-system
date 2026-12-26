-- ============================================================
-- 认证增强：手机号加密存储 + 验证码表
-- 适用：已初始化的 campus_leave 数据库
-- ============================================================
USE `campus_leave`;

ALTER TABLE `sys_user`
    MODIFY COLUMN `phone` varchar(255) DEFAULT NULL COMMENT '手机号（AES 密文）';

ALTER TABLE `sys_user`
    ADD COLUMN `phone_hash` varchar(64) DEFAULT NULL COMMENT '手机号 SHA-256 哈希，用于精确查询' AFTER `phone`;

ALTER TABLE `sys_user`
    ADD KEY `idx_phone_hash` (`phone_hash`);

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
