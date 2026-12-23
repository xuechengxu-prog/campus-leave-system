package com.example.campusleave.service.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.entity.AgentLog;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.entity.WorkflowCheckpoint;
import com.example.campusleave.enumclass.LeaveStatus;
import com.example.campusleave.mapper.AgentLogMapper;
import com.example.campusleave.mapper.LeaveApplicationMapper;
import com.example.campusleave.mapper.WorkflowCheckpointMapper;
import com.example.campusleave.service.ai.agents.ConsultAgentService;
import com.example.campusleave.service.ai.agents.MaterialCheckAgentService;
import com.example.campusleave.service.ai.agents.RiskEvalAgentService;
import com.example.campusleave.service.ai.agents.SupervisorAgentService;
import com.example.campusleave.service.ai.workflow.SupervisorRouter;
import com.example.campusleave.service.ai.workflow.WorkflowContext;
import com.example.campusleave.service.ai.workflow.WorkflowGraph;
import com.example.campusleave.service.ai.workflow.WorkflowState;
import com.example.campusleave.service.ai.workflow.nodes.ConsultNode;
import com.example.campusleave.service.ai.workflow.nodes.MaterialCheckNode;
import com.example.campusleave.service.ai.workflow.nodes.ReportNode;
import com.example.campusleave.service.ai.workflow.nodes.RiskEvalNode;
import com.example.campusleave.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatModel;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class AiAgentService {

    private static final Logger log = LoggerFactory.getLogger(AiAgentService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Resource private ChatModel chatModel;
    @Resource private ConsultAgentService consultAgentService;
    @Resource private MaterialCheckAgentService materialCheckAgentService;
    @Resource private RiskEvalAgentService riskEvalAgentService;
    @Resource private SupervisorAgentService supervisorAgentService;
    @Resource private AgentLogMapper agentLogMapper;
    @Resource private LeaveApplicationMapper leaveApplicationMapper;
    @Resource private WorkflowCheckpointMapper checkpointMapper;
    @Resource private NotificationService notificationService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private final ScheduledExecutorService heartbeatExecutor = Executors.newScheduledThreadPool(1);

    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();
    private final Map<Long, Boolean> runningTasks = new ConcurrentHashMap<>();
    private final Map<Long, AtomicInteger> stepCounters = new ConcurrentHashMap<>();

    // ==================== 工作流启动/恢复 ====================

    public void startWorkflow(Long leaveId) {
        LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
        if (leave == null) {
            log.error("启动AI工作流失败，请假单不存在: leaveId={}", leaveId);
            return;
        }
        String checkpointId = UUID.randomUUID().toString();
        leave.setCheckpointId(checkpointId);
        leave.setStatus(LeaveStatus.AI_RUNNING.getCode());
        leave.setUpdateTime(LocalDateTime.now());
        leaveApplicationMapper.updateById(leave);

        runningTasks.put(leaveId, true);
        stepCounters.put(leaveId, new AtomicInteger(0));
        runWorkflow(leaveId);
    }

    public void resumeWorkflow(Long leaveId, String humanOpinion) {
        LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
        if (leave == null) return;
        leave.setStatus(LeaveStatus.AI_RUNNING.getCode());
        leave.setUpdateTime(LocalDateTime.now());
        leaveApplicationMapper.updateById(leave);

        runningTasks.put(leaveId, true);
        stepCounters.put(leaveId, new AtomicInteger(0));
        runResume(leaveId, humanOpinion);
    }

    // ==================== 状态图驱动的工作流 ====================

    private void runWorkflow(Long leaveId) {
        try {
            LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
            if (leave == null) return;

            pushStep(leaveId, "Supervisor", "Supervisor 监管",
                    "已接收请假申请数据，Supervisor 正在分析并动态调度子 Agent 执行预检流程");

            saveCheckpoint(leaveId, leave.getCheckpointId(), WorkflowState.START, 0, null);

            SupervisorRouter router = new SupervisorRouter(chatModel);

            WorkflowGraph graph = new WorkflowGraph(router)
                    .registerNode(new ConsultNode(consultAgentService))
                    .registerNode(new MaterialCheckNode(materialCheckAgentService))
                    .registerNode(new RiskEvalNode(riskEvalAgentService))
                    .registerNode(new ReportNode(supervisorAgentService))
                    .onStepStart(event -> pushStep(leaveId, event.agentName(), event.agentName(), event.message()))
                    .onStepComplete(event -> {
                        String result = getLatestResultForState(event.context(), event.state());
                        if (result != null) {
                            pushStep(leaveId, event.agentName(), event.agentName(), result);
                        }
                        saveCheckpoint(leaveId, leave.getCheckpointId(),
                                event.state(), event.context().getCurrentStep(),
                                serializeContext(event.context()));
                    })
                    .onRouting(event -> pushStep(leaveId, "Supervisor", "Supervisor 监管",
                            "路由决策 → " + event.state().getDescription() + "（" + event.message() + "）"));

            WorkflowContext context = new WorkflowContext(leaveId, leave);
            graph.run(context);

            ensureReport(leave, context);

            persistResult(leaveId, context);

            saveCheckpoint(leaveId, leave.getCheckpointId(),
                    context.getCurrentState(), context.getCurrentStep(),
                    serializeContext(context));

            pushStep(leaveId, "Supervisor", "Supervisor 监管", buildFinalMessage(context));
            pushComplete(leaveId, context.getFinalStatus() != null
                    ? context.getFinalStatus() : LeaveStatus.PASS.getCode());

        } catch (Exception e) {
            log.error("AI工作流执行失败, leaveId={}", leaveId, e);
            handleError(leaveId, e.getMessage());
        } finally {
            runningTasks.remove(leaveId);
            stepCounters.remove(leaveId);
        }
    }

    private void runResume(Long leaveId, String humanOpinion) {
        try {
            LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
            if (leave == null) return;

            pushStep(leaveId, "Supervisor", "Supervisor 监管",
                    "管理员已介入审核。审核意见：" + humanOpinion + "。Supervisor 正在结合管理员意见生成最终结论...");

            String resumePrompt = """
                    你是校园学生请假管理平台的 Supervisor 监管 Agent。
                    管理员已完成人工审核，现在需要你结合管理员意见和之前的 AI 评估报告，生成最终审核结论。

                    请输出 Markdown 格式的最终结论，包含：
                    ## 人工审核最终结论
                    - 管理员意见摘要
                    - Supervisor 综合判定
                    - 最终结论

                    要求：简洁明了，结论明确为"通过"。

                    原AI评估报告：
                    %s

                    管理员审核意见：%s

                    请基于以上信息，生成最终审核结论。
                    """.formatted(
                    leave.getAiReport() != null ? leave.getAiReport() : "无",
                    humanOpinion);

            String resumeResult;
            try {
                resumeResult = supervisorAgentService.generateReport(resumePrompt);
            } catch (Exception e) {
                log.warn("恢复流程AI调用失败: leaveId={}", leaveId, e);
                resumeResult = "## 人工审核最终结论\n\n管理员审核意见：" + humanOpinion + "\n\n审核结论：通过。";
            }

            pushStep(leaveId, "Supervisor", "Supervisor 监管", resumeResult);

            LeaveApplication update = leaveApplicationMapper.selectById(leaveId);
            String existingReport = update.getAiReport() != null ? update.getAiReport() : "";
            update.setAiReport(existingReport + "\n\n---\n\n" + resumeResult);
            update.setStatus(LeaveStatus.ON_LEAVE.getCode());
            update.setUpdateTime(LocalDateTime.now());
            leaveApplicationMapper.updateById(update);

            notificationService.notifyLeaveApproved(update);

            saveCheckpoint(leaveId, leave.getCheckpointId(), WorkflowState.PASS, 0, null);

            pushStep(leaveId, "Supervisor", "Supervisor 监管",
                    "AI流程恢复完成，请假申请最终状态：【请假中】，已通知班主任与任课老师");
            pushComplete(leaveId, LeaveStatus.ON_LEAVE.getCode());

        } catch (Exception e) {
            log.error("AI工作流恢复失败, leaveId={}", leaveId, e);
            handleError(leaveId, e.getMessage());
        } finally {
            runningTasks.remove(leaveId);
            stepCounters.remove(leaveId);
        }
    }

    // ==================== Checkpoint 持久化 ====================

    private void saveCheckpoint(Long leaveId, String checkpointId,
                                WorkflowState state, int step, String stateData) {
        try {
            WorkflowCheckpoint checkpoint = WorkflowCheckpoint.builder()
                    .leaveId(leaveId)
                    .checkpointId(checkpointId)
                    .stateName(state.name())
                    .stepNumber(step)
                    .stateData(stateData)
                    .createTime(LocalDateTime.now())
                    .updateTime(LocalDateTime.now())
                    .build();
            checkpointMapper.insert(checkpoint);
        } catch (Exception e) {
            log.warn("Checkpoint 保存失败, leaveId={}: {}", leaveId, e.getMessage());
        }
    }

    private String serializeContext(WorkflowContext context) {
        try {
            Map<String, Object> data = new HashMap<>();
            data.put("currentState", context.getCurrentState().name());
            data.put("step", context.getCurrentStep());
            data.put("consultResult", context.getConsultResult());
            data.put("materialResult", context.getMaterialResult());
            data.put("riskResult", context.getRiskResult());
            data.put("riskLevel", context.getRiskLevel());
            data.put("aiReport", context.getAiReport());
            data.put("finalStatus", context.getFinalStatus());
            return objectMapper.writeValueAsString(data);
        } catch (Exception e) {
            return "{}";
        }
    }

    public List<WorkflowCheckpoint> getCheckpoints(Long leaveId) {
        return checkpointMapper.selectList(
                new LambdaQueryWrapper<WorkflowCheckpoint>()
                        .eq(WorkflowCheckpoint::getLeaveId, leaveId)
                        .orderByAsc(WorkflowCheckpoint::getId));
    }

    // ==================== 结果持久化 ====================

    private void persistResult(Long leaveId, WorkflowContext context) {
        LeaveApplication update = leaveApplicationMapper.selectById(leaveId);
        if (update == null) return;

        if (context.getAiReport() != null) {
            update.setAiReport(context.getAiReport());
        }

        String finalStatus;
        if (context.getFinalStatus() != null) {
            finalStatus = context.getFinalStatus();
        } else if (context.getCurrentState() == WorkflowState.WAIT_HUMAN) {
            finalStatus = LeaveStatus.WAIT_HUMAN.getCode();
        } else if (context.getCurrentState() == WorkflowState.NEED_MATERIAL) {
            finalStatus = LeaveStatus.NEED_MATERIAL.getCode();
        } else if (context.getCurrentState() == WorkflowState.PASS) {
            finalStatus = LeaveStatus.PASS.getCode();
        } else if (context.getCurrentState() == WorkflowState.REJECT) {
            finalStatus = LeaveStatus.REJECT.getCode();
        } else {
            finalStatus = LeaveStatus.NEED_MATERIAL.getCode();
        }

        update.setStatus(finalStatus);
        update.setUpdateTime(LocalDateTime.now());
        leaveApplicationMapper.updateById(update);
    }

    /**
     * 若 Supervisor 直接路由到驳回 / 转人工，未经过报告节点，则补一份基础评估报告，
     * 保证请假详情页始终能看到完整的预检依据。
     */
    private void ensureReport(LeaveApplication leave, WorkflowContext context) {
        if (context.getAiReport() != null && !context.getAiReport().isBlank()) {
            return;
        }
        String conclusion = switch (context.getCurrentState()) {
            case WAIT_HUMAN -> "风险等级偏高或存在无法自动判断的情况，已转交辅导员人工审核。";
            case REJECT -> "请假申请不符合校园请假管理规定，预检阶段直接驳回。";
            case NEED_MATERIAL -> "证明材料存在缺失，需补充后重新提交。";
            default -> "AI 预检已完成。";
        };
        String report = "# 请假申请评估报告\n\n"
                + "## 一、申请概述\n"
                + "- 请假类型：" + leave.getLeaveType() + "\n"
                + "- 请假时间：" + leave.getStartTime() + " 至 " + leave.getEndTime() + "\n"
                + "- 请假事由：" + leave.getReason() + "\n\n"
                + "## 二、规则审核结论\n"
                + (context.getConsultResult() != null ? context.getConsultResult() : "规则审核未返回结果") + "\n\n"
                + "## 三、材料核验结论\n"
                + (context.getMaterialResult() != null ? context.getMaterialResult() : "未执行材料核验") + "\n\n"
                + "## 四、风险评估结论\n"
                + (context.getRiskResult() != null ? context.getRiskResult() : "未执行风险评估") + "\n\n"
                + "## 五、综合处理建议\n" + conclusion;
        context.setAiReport(report);
    }

    private String buildFinalMessage(WorkflowContext context) {        return switch (context.getCurrentState()) {
            case PASS -> "风险等级为【" + (context.getRiskLevel() != null ? context.getRiskLevel() : "中")
                    + "】，AI预检完成，请假申请已通过";
            case WAIT_HUMAN -> "风险等级为【高】，已暂停AI流程，转交管理员人工审核";
            case NEED_MATERIAL -> "材料校验发现缺失项，已标记为【需要补材料】";
            case REJECT -> "请假申请不符合要求，已驳回";
            case FAILED -> "AI工作流执行异常，已转人工处理";
            default -> "AI预检完成";
        };
    }

    private String getLatestResultForState(WorkflowContext context, WorkflowState state) {
        return switch (state) {
            case CONSULT -> context.getConsultResult();
            case MATERIAL_CHECK -> context.getMaterialResult();
            case RISK_EVAL -> context.getRiskResult();
            case GENERATE_REPORT -> context.getAiReport();
            default -> null;
        };
    }

    // ==================== SSE 订阅管理 ====================

    public void subscribe(Long leaveId, SseEmitter emitter) {
        emitters.computeIfAbsent(leaveId, k -> new CopyOnWriteArrayList<>()).add(emitter);

        ScheduledFuture<?> heartbeat = heartbeatExecutor.scheduleAtFixedRate(() -> {
            try {
                emitter.send(SseEmitter.event().comment("keepalive"));
            } catch (Exception ignored) {
            }
        }, 15, 15, TimeUnit.SECONDS);

        emitter.onCompletion(() -> {
            heartbeat.cancel(false);
            removeEmitter(leaveId, emitter);
        });
        emitter.onTimeout(() -> {
            heartbeat.cancel(false);
            removeEmitter(leaveId, emitter);
        });
        emitter.onError(e -> {
            heartbeat.cancel(false);
            removeEmitter(leaveId, emitter);
        });

        List<AgentLog> logs = agentLogMapper.selectList(
                new LambdaQueryWrapper<AgentLog>()
                        .eq(AgentLog::getLeaveId, leaveId)
                        .orderByAsc(AgentLog::getStep));

        for (AgentLog logEntry : logs) {
            try {
                emitter.send(SseEmitter.event()
                        .name("agent")
                        .data(Map.of(
                                "agent", logEntry.getAgentName(),
                                "content", logEntry.getOutputContent(),
                                "step", logEntry.getStep(),
                                "time", logEntry.getCreateTime() != null
                                        ? logEntry.getCreateTime().format(TIME_FMT) : ""
                        )));
            } catch (Exception e) {
                removeEmitter(leaveId, emitter);
                return;
            }
        }

        if (runningTasks.getOrDefault(leaveId, false)) {
            try {
                emitter.send(SseEmitter.event()
                        .name("processing")
                        .data(Map.of("message", "AI 正在处理中...")));
            } catch (Exception e) {
                removeEmitter(leaveId, emitter);
            }
        } else {
            LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
            String status = leave != null ? leave.getStatus() : "";
            try {
                emitter.send(SseEmitter.event()
                        .name("complete")
                        .data(Map.of("status", status)));
                emitter.complete();
            } catch (Exception e) {
                emitter.completeWithError(e);
            }
            removeEmitter(leaveId, emitter);
        }
    }

    // ==================== 事件推送 ====================

    private void pushStep(Long leaveId, String agentKey, String agentLabel, String content) {
        int step = 0;
        AtomicInteger counter = stepCounters.get(leaveId);
        if (counter != null) {
            step = counter.incrementAndGet();
        }

        String timestamp = LocalDateTime.now().format(TIME_FMT);
        saveLog(leaveId, agentKey, content, step);

        List<SseEmitter> list = emitters.get(leaveId);
        if (list == null || list.isEmpty()) return;

        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event()
                        .name("agent")
                        .data(Map.of(
                                "agent", agentKey,
                                "agentLabel", agentLabel,
                                "content", content,
                                "step", step,
                                "time", timestamp
                        )));
            } catch (Exception e) {
                removeEmitter(leaveId, emitter);
            }
        }
    }

    private void pushComplete(Long leaveId, String status) {
        List<SseEmitter> list = emitters.get(leaveId);
        if (list == null || list.isEmpty()) return;

        for (SseEmitter emitter : list) {
            try {
                emitter.send(SseEmitter.event()
                        .name("complete")
                        .data(Map.of("status", status)));
                emitter.complete();
            } catch (Exception e) {
                removeEmitter(leaveId, emitter);
            }
        }
        emitters.remove(leaveId);
    }

    // ==================== 工具方法 ====================

    private void saveLog(Long leaveId, String agentName, String content, int step) {
        AgentLog logEntry = AgentLog.builder()
                .leaveId(leaveId)
                .agentName(agentName)
                .outputContent(content)
                .step(step)
                .createTime(LocalDateTime.now())
                .build();
        agentLogMapper.insert(logEntry);
    }

    private void handleError(Long leaveId, String errorMsg) {
        LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
        if (leave != null) {
            leave.setStatus(LeaveStatus.NEED_MATERIAL.getCode());
            leave.setUpdateTime(LocalDateTime.now());
            leaveApplicationMapper.updateById(leave);
        }
        saveLog(leaveId, "System", "AI 工作流执行异常：" + errorMsg
                + "\n\n由于 AI 服务处理异常，请假申请已转人工处理。", 999);
        pushComplete(leaveId, LeaveStatus.NEED_MATERIAL.getCode());
    }

    private void removeEmitter(Long leaveId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(leaveId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) emitters.remove(leaveId);
        }
    }

    public List<AgentLog> getLogsByLeaveId(Long leaveId) {
        return agentLogMapper.selectList(
                new LambdaQueryWrapper<AgentLog>()
                        .eq(AgentLog::getLeaveId, leaveId)
                        .orderByAsc(AgentLog::getStep));
    }

    public boolean isRunning(Long leaveId) {
        return runningTasks.getOrDefault(leaveId, false);
    }
}
