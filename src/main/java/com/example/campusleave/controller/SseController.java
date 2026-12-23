package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.entity.AgentLog;
import com.example.campusleave.service.LeaveService;
import com.example.campusleave.service.ai.AiAgentService;
import com.example.campusleave.util.CurrentUserUtil;
import com.example.campusleave.util.JwtTokenUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@Tag(name = "SSE", description = "AI流式输出接口")
@RestController
@RequestMapping("/api/v1/sse")
public class SseController {

    @Resource
    private AiAgentService aiAgentService;
    @Resource
    private LeaveService leaveService;

    @Operation(summary = "订阅Agent执行流式输出")
    @GetMapping(value = "agent/{leaveId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(@PathVariable Long leaveId) {
        checkPermission(leaveId);
        SseEmitter emitter = new SseEmitter(300_000L);
        aiAgentService.subscribe(leaveId, emitter);
        return emitter;
    }

    @Operation(summary = "获取Agent执行日志")
    @GetMapping("logs/{leaveId}")
    public Result<List<AgentLog>> getLogs(@PathVariable Long leaveId) {
        checkPermission(leaveId);
        return Result.ok(aiAgentService.getLogsByLeaveId(leaveId));
    }

    private void checkPermission(Long leaveId) {
        String token = JwtTokenUtil.getCurrentToken();
        String role = JwtTokenUtil.verifyToken(token).getClaim("role").asString();
        leaveService.checkViewPermission(leaveId, CurrentUserUtil.getUserId(), "admin".equals(role));
    }
}
