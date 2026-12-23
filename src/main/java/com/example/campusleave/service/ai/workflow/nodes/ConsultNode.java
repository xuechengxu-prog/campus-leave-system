package com.example.campusleave.service.ai.workflow.nodes;

import com.example.campusleave.dto.ai.ConsultResult;
import com.example.campusleave.service.ai.agents.ConsultAgentService;
import com.example.campusleave.service.ai.workflow.WorkflowContext;
import com.example.campusleave.service.ai.workflow.WorkflowNode;
import com.example.campusleave.service.ai.workflow.WorkflowState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ConsultNode implements WorkflowNode {

    private static final Logger log = LoggerFactory.getLogger(ConsultNode.class);
    private final ConsultAgentService consultService;

    public ConsultNode(ConsultAgentService consultService) {
        this.consultService = consultService;
    }

    @Override
    public WorkflowState getState() {
        return WorkflowState.CONSULT;
    }

    @Override
    public WorkflowState execute(WorkflowContext context) {
        var leave = context.getLeave();

        String userInput = """
                请假类型：%s
                请假事由：%s
                请假时间：%s 至 %s
                申请人ID：%d
                """.formatted(leave.getLeaveType(), leave.getReason(),
                leave.getStartTime(), leave.getEndTime(), leave.getUserId());

        ConsultResult result;
        try {
            result = consultService.analyze(userInput);
            if (result == null) {
                result = new ConsultResult();
                result.setComplianceStatus("需进一步审查");
                result.setAnalysis("规则审核 Agent 返回空结果");
                result.setRecommendation("建议人工复核");
            }
        } catch (Exception e) {
            log.error("ConsultAgent 调用失败, leaveId={}", context.getLeaveId(), e);
            result = new ConsultResult();
            result.setComplianceStatus("需进一步审查");
            result.setAnalysis("规则审核 Agent 调用失败：" + e.getMessage()
                    + "\n\n由于 AI 服务暂时不可用，此步骤分析可能不完整。");
            result.setRecommendation("建议人工复核");
        }

        String resultStr = result.toString();
        context.setConsultResult(resultStr);
        context.getMetadata().put("consultStructured", result);
        context.recordStep("ConsultAgent", "规则审核分析（合规性：" + result.getComplianceStatus() + "）", resultStr);
        return WorkflowState.CONSULT;
    }
}
