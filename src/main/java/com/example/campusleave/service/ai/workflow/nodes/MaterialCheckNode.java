package com.example.campusleave.service.ai.workflow.nodes;

import com.example.campusleave.dto.ai.MaterialCheckResult;
import com.example.campusleave.service.ai.agents.MaterialCheckAgentService;
import com.example.campusleave.service.ai.workflow.WorkflowContext;
import com.example.campusleave.service.ai.workflow.WorkflowNode;
import com.example.campusleave.service.ai.workflow.WorkflowState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MaterialCheckNode implements WorkflowNode {

    private static final Logger log = LoggerFactory.getLogger(MaterialCheckNode.class);
    private final MaterialCheckAgentService materialService;

    public MaterialCheckNode(MaterialCheckAgentService materialService) {
        this.materialService = materialService;
    }

    @Override
    public WorkflowState getState() {
        return WorkflowState.MATERIAL_CHECK;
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

        MaterialCheckResult result;
        try {
            result = materialService.check(userInput);
            if (result == null) {
                result = new MaterialCheckResult();
                result.setComplete(true);
                result.setMissingItems(java.util.List.of());
                result.setSuggestion("材料核验 Agent 返回空结果，默认材料齐全。");
            }
        } catch (Exception e) {
            log.error("MaterialCheckAgent 调用失败, leaveId={}", context.getLeaveId(), e);
            result = new MaterialCheckResult();
            result.setComplete(true);
            result.setMissingItems(java.util.List.of());
            result.setSuggestion("材料核验 Agent 调用失败：" + e.getMessage()
                    + "\n\n由于 AI 服务暂时不可用，默认材料齐全，继续后续流程。");
        }

        String resultStr = result.toString();
        context.setMaterialResult(resultStr);
        context.getMetadata().put("materialStructured", result);
        context.recordStep("MaterialCheckAgent",
                "材料核验（完整：" + result.isComplete() + "）", resultStr);
        return WorkflowState.MATERIAL_CHECK;
    }
}
