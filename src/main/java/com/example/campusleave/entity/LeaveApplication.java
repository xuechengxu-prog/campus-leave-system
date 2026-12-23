package com.example.campusleave.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.campusleave.enumclass.LeaveStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Builder
@Data
@TableName("leave_application")
public class LeaveApplication {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("user_id")
    private Long userId;

    @TableField("leave_type")
    private String leaveType;

    @TableField("start_time")
    private String startTime;

    @TableField("end_time")
    private String endTime;

    private String reason;

    @Builder.Default
    private String status = LeaveStatus.WAIT_AI.getCode();

    @TableField("ai_report")
    private String aiReport;

    @TableField("checkpoint_id")
    private String checkpointId;

    @TableField("admin_opinion")
    private String adminOpinion;

    @TableField("review_time")
    private LocalDateTime reviewTime;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
