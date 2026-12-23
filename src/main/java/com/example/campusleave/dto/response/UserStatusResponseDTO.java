package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UserStatusResponseDTO {
    private Long id;
    private String username;
    private Integer status;
    private LocalDateTime updateTime;
}
