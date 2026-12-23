package com.example.campusleave.service.ai.workflow.nodes;

import com.example.campusleave.dto.ai.ConsultResult;
import com.example.campusleave.dto.ai.MaterialCheckResult;
import com.example.campusleave.dto.ai.RiskEvalResult;
import com.example.campusleave.service.ai.agents.SupervisorAgentService;
import com.example.campusleave.service.ai.workflow.WorkflowContext;
import com.example.campusleave.service.ai.workflow.WorkflowNode;
import com.example.campusleave.service.ai.workflow.WorkflowState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ReportNode implements WorkflowNode {

    private static final Logger log = LoggerFactory.getLogger(ReportNode.class);
    private final SupervisorAgentService supervisorService;

    public ReportNode(SupervisorAgentService supervisorService) {
        this.supervisorService = supervisorService;
    }

    @Override
    public WorkflowState getState() {
        return WorkflowState.GENERATE_REPORT;
    }

    @Override
    public WorkflowState execute(WorkflowContext context) {
        var leave = context.getLeave();

        ConsultResult consult = (ConsultResult) context.getMetadata().get("consultStructured");
        MaterialCheckResult material = (MaterialCheckResult) context.getMetadata().get("materialStructured");
        RiskEvalResult risk = (RiskEvalResult) context.getMetadata().get("riskStructured");

        String agentOutputs = """
                请假类型：%s
                请假事由：%s
                请假时间：%s 至 %s

                规则审核结果：
                %s

                材料核验结果：
                %s

                风险评估结果：
                %s
                """.formatted(leave.getLeaveType(), leave.getReason(),
                leave.getStartTime(), leave.getEndTime(),
                consult != null ? consult : context.getConsultResult(),
                material != null ? material : context.getMaterialResult(),
                risk != null ? risk : context.getRiskResult());

        String report;
        try {
            report = supervisorService.generateReport(agentOutputs);
            if (report == null || report.isBlank()) {
                report = buildFallbackReport(context, consult, material, risk);
            }
        } catch (Exception e) {
            log.error("报告生成失败, leaveId={}", context.getLeaveId(), e);
            report = buildFallbackReport(context, consult, material, risk);
        }

        context.setAiReport(report);
        context.recordStep("Supervisor", "生成评估报告", report);

        String riskLevel = context.getRiskLevel();
        boolean highRisk = risk != null ? risk.isHighRisk() : "高".equals(riskLevel);
        boolean materialGap = material != null ? !material.isComplete()
                || (material.getMissingItems() != null && !material.getMissingItems().isEmpty())
                : containsMaterialGap(context.getMaterialResult());

        if (highRisk) {
            context.setFinalStatus("WAIT_HUMAN");
            return WorkflowState.WAIT_HUMAN;
        } else if (materialGap) {
            context.setFinalStatus("NEED_MATERIAL");
            return WorkflowState.NEED_MATERIAL;
        } else {
            context.setFinalStatus("PASS");
            return WorkflowState.PASS;
        }
    }

    private String buildFallbackReport(WorkflowContext context,
                                       ConsultResult consult,
                                       MaterialCheckResult material,
                                       RiskEvalResult risk) {
        var leave = context.getLeave();
        return "# 请假申请评估报告\n\n"
                + "## 一、申请概述\n"
                + "请假类型：" + leave.getLeaveType() + "\n"
                + "请假事由：" + leave.getReason() + "\n"
                + "请假时间：" + leave.getStartTime() + " 至 " + leave.getEndTime() + "\n\n"
                + "## 二、规则审核结论\n"
                + (consult != null ? consult : context.getConsultResult() != null ? context.getConsultResult() : "无") + "\n\n"
                + "## 三、材料核验结论\n"
                + (material != null ? material : context.getMaterialResult() != null ? context.getMaterialResult() : "无") + "\n\n"
                + "## 四、风险评估结论\n"
                + (risk != null ? risk : context.getRiskResult() != null ? context.getRiskResult() : "无") + "\n\n"
                + "## 五、综合处理建议\n（报告生成 AI 调用失败，以上为各 Agent 原始输出汇总）";
    }

    private boolean containsMaterialGap(String materialResult) {
        if (materialResult == null) return false;
        return materialResult.contains("缺失") || materialResult.contains("不齐全")
                || materialResult.contains("缺少") || materialResult.contains("未提供");
    }
}
