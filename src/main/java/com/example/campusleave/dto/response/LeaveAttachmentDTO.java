package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LeaveAttachmentDTO {
    private String fileName;
    private String fileUrl;
}
