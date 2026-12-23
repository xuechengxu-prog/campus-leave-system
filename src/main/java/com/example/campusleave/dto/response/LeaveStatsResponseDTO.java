package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class LeaveStatsResponseDTO {
    private long total;
    private long pending;
    private long waitHuman;
    private long passed;
    private long rejected;
    private long needMaterial;
    private long today;
    private double totalDays;
}
