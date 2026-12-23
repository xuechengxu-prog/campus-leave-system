package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.dto.command.LeaveCreateCommandDTO;
import com.example.campusleave.dto.response.LeaveResponseDTO;
import com.example.campusleave.dto.response.LeaveStatsResponseDTO;
import com.example.campusleave.dto.response.PageResponseDTO;
import com.example.campusleave.service.LeaveService;
import com.example.campusleave.util.CurrentUserUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "StudentLeave", description = "学生请假接口")
@RestController
@RequestMapping("/api/v1/student/leave")
public class StudentLeaveController {

    @Resource
    private LeaveService leaveService;

    @Operation(summary = "提交请假申请")
    @PostMapping
    public Result<LeaveResponseDTO> createLeave(@Valid @RequestBody LeaveCreateCommandDTO dto) {
        return Result.ok(leaveService.createLeave(dto, CurrentUserUtil.getUserId()));
    }

    @Operation(summary = "我的请假分页查询")
    @GetMapping("page")
    public Result<PageResponseDTO<LeaveResponseDTO>> getLeavePage(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.ok(leaveService.getLeavePage(CurrentUserUtil.getUserId(), pageNum, pageSize));
    }

    @Operation(summary = "请假详情")
    @GetMapping("{id}")
    public Result<LeaveResponseDTO> getLeaveById(@PathVariable Long id) {
        return Result.ok(leaveService.getLeaveById(id, CurrentUserUtil.getUserId()));
    }

    @Operation(summary = "我的请假统计")
    @GetMapping("stats")
    public Result<LeaveStatsResponseDTO> getStats() {
        return Result.ok(leaveService.getStats(CurrentUserUtil.getUserId()));
    }

    @Operation(summary = "重新触发AI预检")
    @PostMapping("retry/{id}")
    public Result<Void> retryAi(@PathVariable Long id) {
        leaveService.retryAi(id, CurrentUserUtil.getUserId());
        return Result.ok();
    }
}
