package com.example.campusleave.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("notification")
public class Notification {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("receiver_id")
    private Long receiverId;
    private String type;
    private String title;
    private String content;
    @TableField("leave_id")
    private Long leaveId;
    @TableField("course_id")
    private Long courseId;
    @TableField("is_read")
    private Integer isRead;
    @TableField("create_time")
    private LocalDateTime createTime;
}
