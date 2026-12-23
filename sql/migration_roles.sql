-- ============================================================
-- 角色扩展：班主任、任课老师，课表与站内通知
-- MySQL 5.7+
-- ============================================================
USE `campus_leave`;

-- 用户表增加班级归属
ALTER TABLE `sys_user`
    ADD COLUMN `class_id` bigint DEFAULT NULL COMMENT '学生所属班级ID，班主任可为空' AFTER `role`;

-- 班级表
CREATE TABLE IF NOT EXISTS `class_info` (
    `id`              bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `class_name`      varchar(60) NOT NULL COMMENT '班级名称',
    `grade`           varchar(20) DEFAULT NULL COMMENT '年级',
    `head_teacher_id` bigint      DEFAULT NULL COMMENT '班主任用户ID',
    `create_time`     datetime    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_class_name` (`class_name`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='班级表';

-- 课表
CREATE TABLE IF NOT EXISTS `course` (
    `id`            bigint      NOT NULL AUTO_INCREMENT COMMENT '主键',
    `class_id`      bigint      NOT NULL COMMENT '班级ID',
    `course_name`   varchar(80) NOT NULL COMMENT '课程名称',
    `teacher_id`    bigint      DEFAULT NULL COMMENT '任课教师用户ID',
    `teacher_name`  varchar(50) DEFAULT NULL COMMENT '任课教师姓名',
    `weekday`       tinyint     NOT NULL COMMENT '星期 1-7',
    `start_section` tinyint     NOT NULL COMMENT '开始节次',
    `end_section`   tinyint     NOT NULL COMMENT '结束节次',
    `start_week`    tinyint     NOT NULL DEFAULT 1 COMMENT '起始周',
    `end_week`      tinyint     NOT NULL DEFAULT 16 COMMENT '结束周',
    `location`      varchar(80) DEFAULT NULL COMMENT '上课地点',
    `create_time`   datetime    DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_class_weekday` (`class_id`, `weekday`),
    KEY `idx_teacher` (`teacher_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='课表';

-- 站内通知
CREATE TABLE IF NOT EXISTS `notification` (
    `id`          bigint       NOT NULL AUTO_INCREMENT COMMENT '主键',
    `receiver_id` bigint       NOT NULL COMMENT '接收人用户ID',
    `type`        varchar(30)  NOT NULL COMMENT 'LEAVE_NOTICE/COURSE_LEAVE/FEEDBACK',
    `title`       varchar(120) NOT NULL COMMENT '标题',
    `content`     varchar(500) NOT NULL COMMENT '内容',
    `leave_id`    bigint       DEFAULT NULL COMMENT '关联请假单ID',
    `course_id`   bigint       DEFAULT NULL COMMENT '关联课程ID',
    `is_read`     tinyint      NOT NULL DEFAULT 0 COMMENT '0未读 1已读',
    `create_time` datetime     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_receiver_read` (`receiver_id`, `is_read`),
    KEY `idx_leave` (`leave_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT ='站内通知';

-- 种子数据：班主任与任课老师账号（密码均 123456）
INSERT IGNORE INTO `sys_user`
(`id`, `username`, `password`, `email`, `phone`, `status`, `real_name`, `role`, `class_id`, `gender`, `create_time`, `update_time`)
VALUES
(3, 'T2023001', '$2b$10$TXPhjXVV4KteJfHRyy50xe1m4oG0zP1fi18AQNvNqKbi5VID3o5oa',
 'head@campus.edu.cn', '13900000003', 1, '王建国', 'head_teacher', NULL, '男', NOW(), NOW()),
(4, 'T2023002', '$2b$10$TXPhjXVV4KteJfHRyy50xe1m4oG0zP1fi18AQNvNqKbi5VID3o5oa',
 'teacher@campus.edu.cn', '13900000004', 1, '李文博', 'course_teacher', NULL, '男', NOW(), NOW());

INSERT IGNORE INTO `class_info` (`id`, `class_name`, `grade`, `head_teacher_id`, `create_time`)
VALUES (1, '计算机科学与技术2301班', '2023', 3, NOW());

UPDATE `sys_user` SET `class_id` = 1, `role` = 'student'
WHERE `username` IN ('20234601', '20234574') AND `class_id` IS NULL;

-- 示例课表（任课教师：李文博）
INSERT IGNORE INTO `course`
(`id`, `class_id`, `course_name`, `teacher_id`, `teacher_name`, `weekday`, `start_section`, `end_section`, `start_week`, `end_week`, `location`, `create_time`)
VALUES
(1, 1, '高等数学', 4, '李文博', 1, 1, 2, 1, 16, '教学楼A301', NOW()),
(2, 1, '数据结构', 4, '李文博', 3, 3, 4, 1, 16, '实验楼B205', NOW()),
(3, 1, '大学英语', 4, '李文博', 5, 5, 6, 1, 16, '教学楼C102', NOW());
