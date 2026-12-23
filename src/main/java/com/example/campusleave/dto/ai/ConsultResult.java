package com.example.campusleave.dto.ai;

import lombok.Data;

@Data
public class ConsultResult {
    private String complianceStatus;
    private String analysis;
    private String recommendation;

    @Override
    public String toString() {
        return "### 规则审核结果\n\n"
                + "**合规状态**：" + complianceStatus + "\n\n"
                + "**分析**：\n" + analysis + "\n\n"
                + "**建议**：" + recommendation;
    }
}
