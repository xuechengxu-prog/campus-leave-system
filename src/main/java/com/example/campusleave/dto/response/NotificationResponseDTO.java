package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class NotificationResponseDTO {
    private Long id;
    private String type;
    private String title;
    private String content;
    private Long leaveId;
    private Long courseId;
    private Integer isRead;
    private String createTime;
}
