package com.example.campusleave.service.ai.workflow.nodes;

import com.example.campusleave.dto.ai.RiskEvalResult;
import com.example.campusleave.service.ai.agents.RiskEvalAgentService;
import com.example.campusleave.service.ai.workflow.WorkflowContext;
import com.example.campusleave.service.ai.workflow.WorkflowNode;
import com.example.campusleave.service.ai.workflow.WorkflowState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class RiskEvalNode implements WorkflowNode {

    private static final Logger log = LoggerFactory.getLogger(RiskEvalNode.class);
    private final RiskEvalAgentService riskService;

    public RiskEvalNode(RiskEvalAgentService riskService) {
        this.riskService = riskService;
    }

    @Override
    public WorkflowState getState() {
        return WorkflowState.RISK_EVAL;
    }

    @Override
    public WorkflowState execute(WorkflowContext context) {
        var leave = context.getLeave();

        String userInput = """
                请假类型：%s
                请假事由：%s
                请假时间：%s 至 %s

                规则审核结果：
                %s

                材料核验结果：
                %s
                """.formatted(leave.getLeaveType(), leave.getReason(),
                leave.getStartTime(), leave.getEndTime(),
                context.getConsultResult() != null ? context.getConsultResult() : "无",
                context.getMaterialResult() != null ? context.getMaterialResult() : "无");

        RiskEvalResult result;
        try {
            result = riskService.evaluate(userInput);
            if (result == null) {
                result = new RiskEvalResult();
                result.setRiskLevel("中");
                result.setSummary("风险评估 Agent 返回空结果，默认中等风险。");
                result.setRiskFactors(java.util.List.of());
            }
        } catch (Exception e) {
            log.error("RiskEvalAgent 调用失败, leaveId={}", context.getLeaveId(), e);
            result = new RiskEvalResult();
            result.setRiskLevel("中");
            result.setSummary("风险评估 Agent 调用失败：" + e.getMessage()
                    + "\n\n默认中等风险。");
            result.setRiskFactors(java.util.List.of());
        }

        String riskLevel = result.getRiskLevel();
        context.setRiskLevel(riskLevel);
        String resultStr = result.toString();
        context.setRiskResult(resultStr);
        context.getMetadata().put("riskStructured", result);
        context.recordStep("RiskEvalAgent", "风险评估 (等级:" + riskLevel + ")", resultStr);
        return WorkflowState.RISK_EVAL;
    }
}
