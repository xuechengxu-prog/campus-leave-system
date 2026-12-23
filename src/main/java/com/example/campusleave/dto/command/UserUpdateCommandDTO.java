package com.example.campusleave.dto.command;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class UserUpdateCommandDTO {

    @NotNull(message = "用户ID不能为空")
    private Long id;

    private String realName;

    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式错误")
    private String phone;

    @Pattern(regexp = "^[a-zA-Z0-9_.-]+@[a-zA-Z0-9-]+\\.[a-zA-Z0-9-]+$", message = "邮箱格式错误")
    private String email;

    private String role;

    private Integer status;
}
