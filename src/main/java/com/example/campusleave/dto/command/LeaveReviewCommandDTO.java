package com.example.campusleave.dto.command;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LeaveReviewCommandDTO {

    private String adminOpinion;

    @NotBlank(message = "审核结果不能为空")
    private String action;
}
