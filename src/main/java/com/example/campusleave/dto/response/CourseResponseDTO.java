package com.example.campusleave.dto.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CourseResponseDTO {
    private Long id;
    private String courseName;
    private Long teacherId;
    private String teacherName;
    private Integer weekday;
    private Integer startSection;
    private Integer endSection;
    private Integer startWeek;
    private Integer endWeek;
    private String location;
}
