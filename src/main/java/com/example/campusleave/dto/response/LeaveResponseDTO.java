package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
public class LeaveResponseDTO {
    private Long id;
    private Long userId;
    private String studentName;
    private String leaveType;
    private String startTime;
    private String endTime;
    private Double days;
    private String reason;
    private String status;
    private String statusText;
    private String aiReport;
    private String checkpointId;
    private String adminOpinion;
    private LocalDateTime reviewTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
    private List<LeaveAttachmentDTO> attachments;
}
