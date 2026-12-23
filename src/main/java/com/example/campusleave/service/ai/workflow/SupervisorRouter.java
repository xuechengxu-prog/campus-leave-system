package com.example.campusleave.service.ai.workflow;

import com.example.campusleave.service.ai.AgentPrompts;
import dev.langchain4j.model.chat.ChatModel;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class SupervisorRouter {

    private static final Logger log = LoggerFactory.getLogger(SupervisorRouter.class);
    private final ChatModel chatModel;

    private static final Pattern DECISION_PATTERN = Pattern.compile(
            "next_step[:\\s]*[\"']?(\\w+)[\"']?", Pattern.CASE_INSENSITIVE);

    public SupervisorRouter(ChatModel chatModel) {
        this.chatModel = chatModel;
    }

    public RoutingDecision route(WorkflowContext context) {
        if (context.getCurrentState() == WorkflowState.START) {
            log.info("[Supervisor] leaveId={} 初始路由 → CONSULT", context.getLeaveId());
            return new RoutingDecision(WorkflowState.CONSULT, "初始调度：启动规则审核 Agent");
        }

        if (context.getCurrentState() == WorkflowState.GENERATE_REPORT
                || context.getCurrentState().isTerminal()) {
            return new RoutingDecision(context.getCurrentState(), "已达终态或报告生成中");
        }

        String contextSummary = context.buildContextSummary();
        String routingPrompt = AgentPrompts.SUPERVISOR_ROUTING.formatted(contextSummary);

        try {
            String llmResponse = chatModel.chat(routingPrompt);
            return parseDecision(llmResponse, context);
        } catch (Exception e) {
            log.warn("[Supervisor] LLM路由决策失败, 降级为顺序路由: {}", e.getMessage());
            return fallbackRoute(context);
        }
    }

    private RoutingDecision parseDecision(String llmResponse, WorkflowContext context) {
        String nextStep = extractNextStep(llmResponse);
        String reason = extractReason(llmResponse);

        WorkflowState targetState = mapStepToState(nextStep, context);

        log.info("[Supervisor] leaveId={} 路由决策: {} → {} (原因: {})",
                context.getLeaveId(), context.getCurrentState(), targetState, reason);

        return new RoutingDecision(targetState, reason);
    }

    private String extractNextStep(String response) {
        Matcher m = DECISION_PATTERN.matcher(response);
        if (m.find()) {
            return m.group(1).toUpperCase();
        }
        if (response.contains("MATERIAL")) return "MATERIAL_CHECK";
        if (response.contains("RISK")) return "RISK_EVAL";
        if (response.contains("REPORT")) return "GENERATE_REPORT";
        if (response.contains("HUMAN")) return "WAIT_HUMAN";
        if (response.contains("REJECT")) return "REJECT";
        return "CONTINUE";
    }

    private String extractReason(String response) {
        Pattern reasonPattern = Pattern.compile("reason[:\\s]*[\"']?(.+?)[\"']?\\s*$",
                Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
        Matcher m = reasonPattern.matcher(response);
        if (m.find()) {
            return m.group(1).trim();
        }
        return "LLM 路由决策";
    }

    private WorkflowState mapStepToState(String step, WorkflowContext context) {
        return switch (step) {
            case "CONSULT" -> context.getConsultResult() == null
                    ? WorkflowState.CONSULT
                    : WorkflowState.MATERIAL_CHECK;
            case "MATERIAL_CHECK", "MATERIAL" -> context.getMaterialResult() == null
                    ? WorkflowState.MATERIAL_CHECK
                    : WorkflowState.RISK_EVAL;
            case "RISK_EVAL", "RISK" -> context.getRiskResult() == null
                    ? WorkflowState.RISK_EVAL
                    : WorkflowState.GENERATE_REPORT;
            case "GENERATE_REPORT", "REPORT" -> WorkflowState.GENERATE_REPORT;
            case "WAIT_HUMAN", "HUMAN" -> WorkflowState.WAIT_HUMAN;
            case "REJECT" -> WorkflowState.REJECT;
            case "PASS" -> WorkflowState.PASS;
            default -> fallbackRoute(context).targetState();
        };
    }

    private RoutingDecision fallbackRoute(WorkflowContext context) {
        return switch (context.getCurrentState()) {
            case START -> new RoutingDecision(WorkflowState.CONSULT, "降级路由：启动规则审核");
            case CONSULT -> new RoutingDecision(WorkflowState.MATERIAL_CHECK, "降级路由：材料核验");
            case MATERIAL_CHECK -> new RoutingDecision(WorkflowState.RISK_EVAL, "降级路由：风险评估");
            case RISK_EVAL -> new RoutingDecision(WorkflowState.GENERATE_REPORT, "降级路由：生成报告");
            default -> new RoutingDecision(WorkflowState.GENERATE_REPORT, "降级路由：生成报告");
        };
    }

    public record RoutingDecision(WorkflowState targetState, String reason) {}
}
