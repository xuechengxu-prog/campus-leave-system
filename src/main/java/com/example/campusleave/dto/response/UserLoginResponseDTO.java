package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserLoginResponseDTO {
    private String token;
    private Long userId;
    private String role;
    private String realName;
}
