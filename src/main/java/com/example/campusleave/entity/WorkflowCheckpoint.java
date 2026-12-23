package com.example.campusleave.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("workflow_checkpoint")
public class WorkflowCheckpoint {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("leave_id")
    private Long leaveId;

    @TableField("checkpoint_id")
    private String checkpointId;

    @TableField("state_name")
    private String stateName;

    @TableField("step_number")
    private Integer stepNumber;

    @TableField("state_data")
    private String stateData;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;
}
