package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.dto.command.PasswordResetCodeCommandDTO;
import com.example.campusleave.dto.command.PasswordResetCommandDTO;
import com.example.campusleave.dto.command.SmsCodeCommandDTO;
import com.example.campusleave.dto.command.SmsLoginCommandDTO;
import com.example.campusleave.dto.command.UserLoginCommandDTO;
import com.example.campusleave.dto.command.UserRegisterCommandDTO;
import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.dto.response.UserLoginResponseDTO;
import com.example.campusleave.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Auth", description = "用户认证相关接口")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @Resource
    private AuthService authService;

    @Operation(summary = "用户登录")
    @PostMapping("login")
    public Result<UserLoginResponseDTO> login(@Valid @RequestBody UserLoginCommandDTO loginDTO) {
        return Result.ok(authService.login(loginDTO));
    }

    @Operation(summary = "学生注册")
    @PostMapping("register")
    public Result<UserDetailResponseDTO> register(@Valid @RequestBody UserRegisterCommandDTO registerDTO) {
        return Result.ok(authService.register(registerDTO));
    }

    @Operation(summary = "发送邮箱密码重置验证码")
    @PostMapping("password/code")
    public Result<Void> sendPasswordResetCode(@Valid @RequestBody PasswordResetCodeCommandDTO dto) {
        authService.sendPasswordResetCode(dto);
        return Result.ok();
    }

    @Operation(summary = "邮箱验证码重置密码")
    @PostMapping("password/reset")
    public Result<Void> resetPassword(@Valid @RequestBody PasswordResetCommandDTO dto) {
        authService.resetPassword(dto);
        return Result.ok();
    }

    @Operation(summary = "发送手机登录验证码")
    @PostMapping("sms/code")
    public Result<Void> sendLoginCode(@Valid @RequestBody SmsCodeCommandDTO dto) {
        authService.sendLoginCode(dto);
        return Result.ok();
    }

    @Operation(summary = "手机号验证码登录")
    @PostMapping("login/sms")
    public Result<UserLoginResponseDTO> loginBySms(@Valid @RequestBody SmsLoginCommandDTO dto) {
        return Result.ok(authService.loginBySms(dto));
    }
}
