package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class UserDetailResponseDTO {
    private Long id;
    private String username;
    private String realName;
    private String phone;
    private String email;
    private String role;
    private Integer status;
    private String gender;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
