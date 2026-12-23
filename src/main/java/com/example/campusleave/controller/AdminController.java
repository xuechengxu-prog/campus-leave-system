package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.dto.command.LeaveReviewCommandDTO;
import com.example.campusleave.dto.command.UserUpdateCommandDTO;
import com.example.campusleave.dto.response.LeaveResponseDTO;
import com.example.campusleave.dto.response.LeaveStatsResponseDTO;
import com.example.campusleave.dto.response.PageResponseDTO;
import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.dto.response.UserStatusResponseDTO;
import com.example.campusleave.service.AdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Admin", description = "管理员相关接口")
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('admin')")
public class AdminController {

    @Resource
    private AdminService adminService;

    @Operation(summary = "用户分页列表（多条件筛选）")
    @GetMapping("user/page")
    public Result<PageResponseDTO<UserDetailResponseDTO>> getUserPage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String realName,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Integer status) {
        return Result.ok(adminService.getUserPage(pageNum, pageSize, username, realName, phone, role, status));
    }

    @Operation(summary = "获取用户详情")
    @GetMapping("user/{id}")
    public Result<UserDetailResponseDTO> getUserById(@PathVariable Long id) {
        return Result.ok(adminService.getUserById(id));
    }

    @Operation(summary = "编辑用户信息")
    @PutMapping("user/update")
    public Result<UserDetailResponseDTO> updateUser(@Valid @RequestBody UserUpdateCommandDTO dto) {
        return Result.ok(adminService.updateUser(dto));
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("user/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        adminService.deleteUser(id);
        return Result.ok();
    }

    @Operation(summary = "切换用户状态（启用/禁用）")
    @PutMapping("user/status/{id}")
    public Result<UserStatusResponseDTO> toggleUserStatus(@PathVariable Long id) {
        return Result.ok(adminService.toggleUserStatus(id));
    }

    @Operation(summary = "全量请假单分页查询（支持筛选）")
    @GetMapping("leave/page")
    public Result<PageResponseDTO<LeaveResponseDTO>> getLeavePage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String leaveType,
            @RequestParam(required = false) String studentName) {
        return Result.ok(adminService.getLeavePage(pageNum, pageSize, status, leaveType, studentName));
    }

    @Operation(summary = "请假单详情")
    @GetMapping("leave/{id}")
    public Result<LeaveResponseDTO> getLeaveDetail(@PathVariable Long id) {
        return Result.ok(adminService.getLeaveDetail(id));
    }

    @Operation(summary = "人工审核 — 通过或驳回")
    @PostMapping("leave/review/{leaveId}")
    public Result<LeaveResponseDTO> reviewLeave(@PathVariable Long leaveId,
                                                @Valid @RequestBody LeaveReviewCommandDTO dto) {
        return Result.ok(adminService.reviewLeave(leaveId, dto));
    }

    @Operation(summary = "请假数据统计")
    @GetMapping("leave/stats")
    public Result<LeaveStatsResponseDTO> getLeaveStats() {
        return Result.ok(adminService.getLeaveStats());
    }
}
