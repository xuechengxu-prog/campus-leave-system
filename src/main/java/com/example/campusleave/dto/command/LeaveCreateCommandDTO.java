package com.example.campusleave.dto.command;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;

@Data
public class LeaveCreateCommandDTO {

    @NotBlank(message = "请假类型不能为空")
    private String leaveType;

    @NotBlank(message = "请假开始时间不能为空")
    private String startTime;

    @NotBlank(message = "请假结束时间不能为空")
    private String endTime;

    @NotBlank(message = "请假事由不能为空")
    private String reason;

    private List<LeaveAttachmentDTO> attachments;
}
