package com.example.campusleave.service.convert;

import com.example.campusleave.dto.command.LeaveCreateCommandDTO;
import com.example.campusleave.dto.response.LeaveAttachmentDTO;
import com.example.campusleave.dto.response.LeaveResponseDTO;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.enumclass.LeaveStatus;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

public class LeaveConvert {

    private static final DateTimeFormatter MINUTE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");
    private static final DateTimeFormatter SPACE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public static LeaveApplication commandToEntity(LeaveCreateCommandDTO dto, Long userId) {
        return LeaveApplication.builder()
                .userId(userId)
                .leaveType(dto.getLeaveType())
                .startTime(dto.getStartTime())
                .endTime(dto.getEndTime())
                .reason(dto.getReason())
                .status(LeaveStatus.WAIT_AI.getCode())
                .createTime(LocalDateTime.now())
                .updateTime(LocalDateTime.now())
                .build();
    }

    public static LeaveResponseDTO entityToResponse(LeaveApplication leave,
                                                    String studentName,
                                                    List<LeaveAttachmentDTO> attachments) {
        return LeaveResponseDTO.builder()
                .id(leave.getId())
                .userId(leave.getUserId())
                .studentName(studentName)
                .leaveType(leave.getLeaveType())
                .startTime(leave.getStartTime())
                .endTime(leave.getEndTime())
                .days(calculateDays(leave.getStartTime(), leave.getEndTime()))
                .reason(leave.getReason())
                .status(leave.getStatus())
                .statusText(statusText(leave.getStatus()))
                .aiReport(leave.getAiReport())
                .checkpointId(leave.getCheckpointId())
                .adminOpinion(leave.getAdminOpinion())
                .reviewTime(leave.getReviewTime())
                .createTime(leave.getCreateTime())
                .updateTime(leave.getUpdateTime())
                .attachments(attachments)
                .build();
    }

    public static String statusText(String status) {
        for (LeaveStatus item : LeaveStatus.values()) {
            if (item.getCode().equals(status)) {
                return item.getDescription();
            }
        }
        return status;
    }

    public static Double calculateDays(String startTime, String endTime) {
        LocalDateTime start = parseDateTime(startTime);
        LocalDateTime end = parseDateTime(endTime);
        if (start == null || end == null || !end.isAfter(start)) {
            return 0.0;
        }
        double hours = Duration.between(start, end).toMinutes() / 60.0;
        return Math.round(hours / 24.0 * 10) / 10.0;
    }

    public static LocalDateTime parseDateTime(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String text = value.trim();
        try {
            return LocalDateTime.parse(text, MINUTE_FORMATTER);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDateTime.parse(text, SPACE_FORMATTER);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDateTime.parse(text);
        } catch (DateTimeParseException ignored) {
        }
        try {
            return LocalDate.parse(text).atStartOfDay();
        } catch (DateTimeParseException ignored) {
        }
        return null;
    }
}
