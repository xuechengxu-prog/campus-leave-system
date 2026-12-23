package com.example.campusleave.service.convert;

import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.dto.response.UserLoginResponseDTO;
import com.example.campusleave.dto.command.UserRegisterCommandDTO;
import com.example.campusleave.entity.User;
import com.example.campusleave.enumclass.UserStatus;
import com.example.campusleave.util.SensitiveDataUtil;

import java.time.LocalDateTime;

public class UserConvert {

    public static UserDetailResponseDTO entityToUserDetailResponseDTO(User user) {
        return UserDetailResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .phone(SensitiveDataUtil.decrypt(user.getPhone()))
                .email(user.getEmail())
                .role(user.getRole())
                .status(user.getStatus())
                .gender(user.getGender())
                .createTime(user.getCreateTime())
                .updateTime(user.getUpdateTime())
                .build();
    }

    public static UserLoginResponseDTO entityToLoginResponseDTO(User user, String token) {
        return UserLoginResponseDTO.builder()
                .token(token)
                .userId(user.getId())
                .role(user.getRole())
                .realName(user.getRealName())
                .build();
    }

    public static User registerCommandToEntity(UserRegisterCommandDTO dto, String encodedPassword) {
        return User.builder()
                .username(dto.getUsername())
                .password(encodedPassword)
                .email(dto.getEmail())
                .phone(dto.getPhone())
                .status(UserStatus.NORMAL.getCode())
                .realName(dto.getRealName())
                .role("student")
                .gender(dto.getGender())
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();
    }
}
