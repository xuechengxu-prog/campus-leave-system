package com.example.campusleave.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Builder
@Data
@TableName("agent_log")
public class AgentLog {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("leave_id")
    private Long leaveId;

    @TableField("agent_name")
    private String agentName;

    @TableField("output_content")
    private String outputContent;

    @TableField("step")
    private Integer step;

    @TableField("create_time")
    private LocalDateTime createTime;
}
