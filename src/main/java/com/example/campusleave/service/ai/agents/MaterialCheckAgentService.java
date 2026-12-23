package com.example.campusleave.service.ai.agents;

import com.example.campusleave.dto.ai.MaterialCheckResult;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;

public interface MaterialCheckAgentService {

    @SystemMessage("""
        你是校园学生请假管理平台的材料核验 Agent（MaterialCheckAgent）。
        你的职责是：
        1. 根据请假类型，判断所需提交的证明材料是否齐全
        2. 列出缺失的材料项
        3. 给出材料补充建议

        你拥有一个工具 getStudentHistory，可以通过它查询学生的历史请假记录。
        如需参考学生历史记录，请主动调用。

        返回 JSON 格式：
        {
          "complete": true/false,
          "missingItems": ["缺失材料1", "缺失材料2"],
          "suggestion": "材料补充建议"
        }
        """)
    MaterialCheckResult check(@UserMessage String leaveInfo);
}
