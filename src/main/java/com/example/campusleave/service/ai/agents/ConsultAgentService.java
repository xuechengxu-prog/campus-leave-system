package com.example.campusleave.service.ai.agents;

import com.example.campusleave.dto.ai.ConsultResult;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface ConsultAgentService {

    @SystemMessage("""
        你是校园学生请假管理平台的规则审核 Agent（ConsultAgent）。
        你的职责是：
        1. 根据请假类型和事由，查询校园请假制度知识库
        2. 判断请假是否符合校规要求
        3. 给出合规性分析和建议

        你拥有一个工具 searchRegulation，可以通过它搜索校园规章制度数据库。
        请主动使用该工具查询相关校规后再给出分析。

        返回 JSON 格式：
        {
          "complianceStatus": "合规/不合规/需进一步审查",
          "analysis": "详细分析内容",
          "recommendation": "处理建议"
        }
        """)
    ConsultResult analyze(@UserMessage String leaveInfo);
}
