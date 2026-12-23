package com.example.campusleave.service.ai.workflow;

import com.example.campusleave.entity.LeaveApplication;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorkflowContext {

    private final Long leaveId;
    private final LeaveApplication leave;
    private WorkflowState currentState;
    private WorkflowState previousState;
    private final LocalDateTime startTime;

    private String consultResult;
    private String materialResult;
    private String riskResult;
    private String riskLevel;
    private String aiReport;
    private String finalStatus;

    private final List<String> executionHistory = new ArrayList<>();
    private final Map<String, Object> metadata = new HashMap<>();

    private int maxSteps = 10;
    private int currentStep = 0;

    public WorkflowContext(Long leaveId, LeaveApplication leave) {
        this.leaveId = leaveId;
        this.leave = leave;
        this.currentState = WorkflowState.START;
        this.startTime = LocalDateTime.now();
    }

    public void recordStep(String agentName, String action, String result) {
        executionHistory.add(String.format("[%s] %s: %s → %s",
                LocalDateTime.now().toLocalTime(), agentName, action,
                result != null && result.length() > 80 ? result.substring(0, 80) + "..." : result));
    }

    public void transitionTo(WorkflowState nextState) {
        this.previousState = this.currentState;
        this.currentState = nextState;
        this.currentStep++;
    }

    public boolean canContinue() {
        return currentStep < maxSteps && !currentState.isTerminal();
    }

    public String buildContextSummary() {
        StringBuilder sb = new StringBuilder();
        sb.append("当前工作流状态：").append(currentState.getDescription()).append("\n");
        sb.append("已执行步骤数：").append(currentStep).append("\n");
        if (consultResult != null) {
            sb.append("规则审核结果：").append(truncate(consultResult, 200)).append("\n");
        }
        if (materialResult != null) {
            sb.append("材料核验结果：").append(truncate(materialResult, 200)).append("\n");
        }
        if (riskResult != null) {
            sb.append("风险评估结果：").append(truncate(riskResult, 200)).append("\n");
        }
        if (riskLevel != null) {
            sb.append("风险等级：").append(riskLevel).append("\n");
        }
        return sb.toString();
    }

    private String truncate(String s, int max) {
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }

    public Long getLeaveId() { return leaveId; }
    public LeaveApplication getLeave() { return leave; }
    public WorkflowState getCurrentState() { return currentState; }
    public WorkflowState getPreviousState() { return previousState; }
    public LocalDateTime getStartTime() { return startTime; }
    public String getConsultResult() { return consultResult; }
    public void setConsultResult(String consultResult) { this.consultResult = consultResult; }
    public String getMaterialResult() { return materialResult; }
    public void setMaterialResult(String materialResult) { this.materialResult = materialResult; }
    public String getRiskResult() { return riskResult; }
    public void setRiskResult(String riskResult) { this.riskResult = riskResult; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public String getAiReport() { return aiReport; }
    public void setAiReport(String aiReport) { this.aiReport = aiReport; }
    public String getFinalStatus() { return finalStatus; }
    public void setFinalStatus(String finalStatus) { this.finalStatus = finalStatus; }
    public List<String> getExecutionHistory() { return executionHistory; }
    public Map<String, Object> getMetadata() { return metadata; }
    public int getCurrentStep() { return currentStep; }
    public int getMaxSteps() { return maxSteps; }
}
