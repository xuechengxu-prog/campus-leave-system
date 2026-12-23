package com.example.campusleave.dto.ai;

import lombok.Data;

import java.util.List;

@Data
public class MaterialCheckResult {
    private boolean complete;
    private List<String> missingItems;
    private String suggestion;

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder("### 材料核验结果\n\n");
        sb.append("**材料完整性**：").append(complete ? "齐全" : "缺失").append("\n\n");
        if (missingItems != null && !missingItems.isEmpty()) {
            sb.append("**缺失项**：\n");
            for (String item : missingItems) {
                sb.append("- ").append(item).append("\n");
            }
            sb.append("\n");
        }
        sb.append("**建议**：").append(suggestion);
        return sb.toString();
    }
}
