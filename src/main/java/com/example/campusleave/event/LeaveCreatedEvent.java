package com.example.campusleave.event;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class LeaveCreatedEvent {
    private final Long leaveId;
}
