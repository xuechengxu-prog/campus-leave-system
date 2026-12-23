package com.example.campusleave.service.ai.workflow;

public interface WorkflowNode {

    WorkflowState getState();

    WorkflowState execute(WorkflowContext context);

    default String getNodeName() {
        return getState().getDescription();
    }
}
