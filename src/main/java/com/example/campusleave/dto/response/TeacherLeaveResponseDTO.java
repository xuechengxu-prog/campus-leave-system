package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class TeacherLeaveResponseDTO {
    private Long id;
    private Long userId;
    private String studentName;
    private String username;
    private String leaveType;
    private String startTime;
    private String endTime;
    private Double days;
    private String status;
    private String statusText;
    private String adminOpinion;
    private String courseName;
    private String courseTime;
    private LocalDateTime createTime;
}
