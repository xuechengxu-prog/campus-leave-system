package com.example.campusleave.enumclass;

import lombok.Getter;

@Getter
public enum LeaveStatus {

    WAIT_AI("WAIT_AI", "待AI处理"),
    AI_RUNNING("AI_RUNNING", "AI处理中"),
    NEED_MATERIAL("NEED_MATERIAL", "需要补材料"),
    WAIT_HUMAN("WAIT_HUMAN", "待人工审核"),
    PASS("PASS", "审核通过"),
    ON_LEAVE("ON_LEAVE", "请假中"),
    REJECT("REJECT", "审核驳回");

    private final String code;
    private final String description;

    LeaveStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }
}
