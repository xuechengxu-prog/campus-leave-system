package com.example.campusleave.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class LeaveReviewedEvent {
    private final Long leaveId;
    private final String adminOpinion;
}
