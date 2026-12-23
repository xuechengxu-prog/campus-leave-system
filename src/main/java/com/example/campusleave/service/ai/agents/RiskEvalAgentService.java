package com.example.campusleave.service.ai.agents;

import com.example.campusleave.dto.ai.RiskEvalResult;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface RiskEvalAgentService {

    @SystemMessage("""
        你是校园学生请假管理平台的风险评估 Agent（RiskEvalAgent）。
        你的职责是：
        1. 综合规则审核结果和材料核验结果，评估请假申请的风险等级
        2. 识别潜在风险因素
        3. 给出风险等级判定：低/中/高

        风险等级判定标准：
        - 低：请假合规，材料齐全，无异常
        - 中：请假基本合规，但有轻微材料缺失或不确定因素
        - 高：请假存在明显违规、材料严重缺失、或涉及安全风险

        返回 JSON 格式：
        {
          "riskLevel": "低/中/高",
          "summary": "风险评估摘要",
          "riskFactors": ["风险因素1", "风险因素2"]
        }
        """)
    RiskEvalResult evaluate(@UserMessage String analysisContext);
}
