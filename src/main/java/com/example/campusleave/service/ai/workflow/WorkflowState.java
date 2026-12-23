package com.example.campusleave.service.ai.workflow;

public enum WorkflowState {

    START("工作流启动"),
    CONSULT("规则审核 Agent 执行中"),
    MATERIAL_CHECK("材料核验 Agent 执行中"),
    RISK_EVAL("风险评估 Agent 执行中"),
    GENERATE_REPORT("生成评估报告中"),
    WAIT_HUMAN("转交人工审核"),
    PASS("审核通过"),
    NEED_MATERIAL("需要补充材料"),
    REJECT("驳回"),
    FAILED("执行异常");

    private final String description;

    WorkflowState(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }

    public boolean isTerminal() {
        return this == PASS || this == NEED_MATERIAL || this == REJECT
                || this == FAILED || this == WAIT_HUMAN;
    }
}
