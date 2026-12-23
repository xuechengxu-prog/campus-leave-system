package com.example.campusleave.dto.ai;

import lombok.Data;

import java.util.List;

@Data
public class RiskEvalResult {
    private String riskLevel;
    private String summary;
    private List<String> riskFactors;

    public boolean isHighRisk() {
        return "高".equals(riskLevel) || "high".equalsIgnoreCase(riskLevel);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("### 风险评估报告\n\n");
        sb.append("**风险等级**：").append(riskLevel).append("\n\n");
        sb.append("**评估摘要**：\n").append(summary).append("\n\n");
        if (riskFactors != null && !riskFactors.isEmpty()) {
            sb.append("**风险因素**：\n");
            for (String factor : riskFactors) {
                sb.append("- ").append(factor).append("\n");
            }
        }
        return sb.toString();
    }
}
