package com.example.campusleave.dto.command;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRegisterCommandDTO {

    @NotBlank(message = "学号不能为空")
    @Pattern(regexp = "^\\d{8}$", message = "学号必须为8位数字")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 12, message = "密码长度必须在6到12之间")
    @Pattern(regexp = "^(?=.*[A-Z])(?=.*[!@#$%^&*(),.?\":{}|<>_\\-+=;'\\[\\]~`/\\\\]).{6,12}$",
            message = "密码必须包含大写字母和特殊字符")
    private String password;

    @NotBlank(message = "确认密码不能为空")
    @Size(min = 6, max = 12, message = "确认密码长度必须在6到12之间")
    private String confirmPassword;

    @Pattern(regexp = "^$|^[a-zA-Z0-9_.-]+@([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}$", message = "邮箱格式错误")
    private String email;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式错误")
    private String phone;

    @NotBlank(message = "真实姓名不能为空")
    private String realName;

    @NotBlank(message = "性别不能为空")
    @Pattern(regexp = "^[男|女]$", message = "性别只能是男或女")
    private String gender;
}
