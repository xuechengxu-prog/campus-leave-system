package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.service.UserService;
import com.example.campusleave.util.CurrentUserUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "User", description = "用户信息相关接口")
@RestController
@RequestMapping("/api/v1/user")
public class UserController {

    @Resource
    private UserService userService;

    @Operation(summary = "获取当前用户信息")
    @GetMapping("info")
    public Result<UserDetailResponseDTO> info() {
        return Result.ok(userService.getUserById(CurrentUserUtil.getUserId()));
    }
}
