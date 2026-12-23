package com.example.campusleave.service.ai.workflow;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class WorkflowGraph {

    private static final Logger log = LoggerFactory.getLogger(WorkflowGraph.class);

    private final Map<WorkflowState, WorkflowNode> nodes = new HashMap<>();
    private final SupervisorRouter router;
    private Consumer<StepEvent> onStepStart;
    private Consumer<StepEvent> onStepComplete;
    private Consumer<StepEvent> onRouting;

    public record StepEvent(WorkflowState state, String agentName, String message, WorkflowContext context) {}

    public WorkflowGraph(SupervisorRouter router) {
        this.router = router;
    }

    public WorkflowGraph registerNode(WorkflowNode node) {
        nodes.put(node.getState(), node);
        return this;
    }

    public WorkflowGraph onStepStart(Consumer<StepEvent> handler) {
        this.onStepStart = handler;
        return this;
    }

    public WorkflowGraph onStepComplete(Consumer<StepEvent> handler) {
        this.onStepComplete = handler;
        return this;
    }

    public WorkflowGraph onRouting(Consumer<StepEvent> handler) {
        this.onRouting = handler;
        return this;
    }

    public void run(WorkflowContext context) {
        log.info("[WorkflowGraph] 启动工作流, leaveId={}", context.getLeaveId());

        while (context.canContinue()) {
            WorkflowState current = context.getCurrentState();

            if (current.isTerminal()) {
                log.info("[WorkflowGraph] 工作流到达终态: {}, leaveId={}", current, context.getLeaveId());
                break;
            }

            if (current == WorkflowState.START) {
                SupervisorRouter.RoutingDecision decision = router.route(context);
                context.recordStep("Supervisor", "路由决策", decision.reason());
                if (onRouting != null) {
                    onRouting.accept(new StepEvent(decision.targetState(), "Supervisor",
                            decision.reason(), context));
                }
                context.transitionTo(decision.targetState());
                continue;
            }

            WorkflowNode node = nodes.get(current);
            if (node == null) {
                log.error("[WorkflowGraph] 未找到状态 {} 对应的节点, leaveId={}", current, context.getLeaveId());
                context.transitionTo(WorkflowState.FAILED);
                break;
            }

            if (onStepStart != null) {
                onStepStart.accept(new StepEvent(current, getAgentName(current),
                        "正在分析中，请稍候...", context));
            }

            WorkflowState nodeResult = node.execute(context);

            if (onStepComplete != null) {
                onStepComplete.accept(new StepEvent(current, getAgentName(current),
                        getLatestResult(context), context));
            }

            if (nodeResult.isTerminal()) {
                context.transitionTo(nodeResult);
                log.info("[WorkflowGraph] 节点 {} 返回终态 {}, leaveId={}",
                        current, nodeResult, context.getLeaveId());
                break;
            }

            SupervisorRouter.RoutingDecision decision = router.route(context);
            context.recordStep("Supervisor", "路由决策", decision.reason());
            if (onRouting != null) {
                onRouting.accept(new StepEvent(decision.targetState(), "Supervisor",
                        decision.reason(), context));
            }

            if (decision.targetState() == current && !decision.targetState().isTerminal()) {
                log.warn("[WorkflowGraph] Supervisor 路由回当前状态 {}, 可能死循环, 强制推进, leaveId={}",
                        current, context.getLeaveId());
                context.transitionTo(forceAdvance(context));
            } else {
                context.transitionTo(decision.targetState());
            }
        }

        if (!context.getCurrentState().isTerminal()) {
            log.warn("[WorkflowGraph] 达到最大步数 {}, 强制终止, leaveId={}",
                    context.getMaxSteps(), context.getLeaveId());
            context.transitionTo(WorkflowState.FAILED);
        }

        log.info("[WorkflowGraph] 工作流结束, 最终状态: {}, 总步数: {}, leaveId={}",
                context.getCurrentState(), context.getCurrentStep(), context.getLeaveId());
    }

    private WorkflowState forceAdvance(WorkflowContext context) {
        return switch (context.getCurrentState()) {
            case CONSULT -> WorkflowState.MATERIAL_CHECK;
            case MATERIAL_CHECK -> WorkflowState.RISK_EVAL;
            case RISK_EVAL -> WorkflowState.GENERATE_REPORT;
            default -> WorkflowState.GENERATE_REPORT;
        };
    }

    private String getAgentName(WorkflowState state) {
        return switch (state) {
            case CONSULT -> "ConsultAgent";
            case MATERIAL_CHECK -> "MaterialCheckAgent";
            case RISK_EVAL -> "RiskEvalAgent";
            case GENERATE_REPORT -> "Supervisor";
            default -> "Supervisor";
        };
    }

    private String getLatestResult(WorkflowContext context) {
        return switch (context.getCurrentState()) {
            case CONSULT -> context.getConsultResult();
            case MATERIAL_CHECK -> context.getMaterialResult();
            case RISK_EVAL -> context.getRiskResult();
            case GENERATE_REPORT -> context.getAiReport();
            default -> null;
        };
    }
}
