-- 验证码存储改造：明文改为 BCrypt 哈希
-- 说明：code 列由 varchar(10) 扩到 varchar(100) 以容纳 BCrypt 结果；
--       历史明文验证码全部失效，校验逻辑已改为哈希比对，旧记录无法再被使用。

ALTER TABLE `verify_code`
    MODIFY COLUMN `code` VARCHAR(100) NOT NULL COMMENT '验证码哈希（BCrypt）';

DELETE FROM `verify_code`;
