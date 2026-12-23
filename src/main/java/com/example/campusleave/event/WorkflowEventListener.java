package com.example.campusleave.event;

import com.example.campusleave.service.ai.AiAgentService;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
public class WorkflowEventListener {

    private static final Logger log = LoggerFactory.getLogger(WorkflowEventListener.class);

    @Resource
    private AiAgentService aiAgentService;

    @Async("workflowExecutor")
    @EventListener
    public void onLeaveCreated(LeaveCreatedEvent event) {
        log.info("[Event] 收到请假单创建事件, leaveId={}, 线程: {}", event.getLeaveId(), Thread.currentThread().getName());
        try {
            aiAgentService.startWorkflow(event.getLeaveId());
        } catch (Exception e) {
            log.error("[Event] 工作流启动失败, leaveId={}", event.getLeaveId(), e);
        }
    }

    @Async("workflowExecutor")
    @EventListener
    public void onLeaveReviewed(LeaveReviewedEvent event) {
        log.info("[Event] 收到人工审核完成事件, leaveId={}, 线程: {}", event.getLeaveId(), Thread.currentThread().getName());
        try {
            aiAgentService.resumeWorkflow(event.getLeaveId(), event.getAdminOpinion());
        } catch (Exception e) {
            log.error("[Event] 工作流恢复失败, leaveId={}", event.getLeaveId(), e);
        }
    }
}
