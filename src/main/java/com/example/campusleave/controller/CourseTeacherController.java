package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.dto.response.CourseResponseDTO;
import com.example.campusleave.dto.response.TeacherLeaveResponseDTO;
import com.example.campusleave.service.CourseTeacherService;
import com.example.campusleave.util.CurrentUserUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "CourseTeacher", description = "任课老师相关接口")
@RestController
@RequestMapping("/api/v1/teacher")
@PreAuthorize("hasAuthority('course_teacher')")
public class CourseTeacherController {

    @Resource
    private CourseTeacherService courseTeacherService;

    @Operation(summary = "我的课程")
    @GetMapping("courses")
    public Result<List<CourseResponseDTO>> courses() {
        return Result.ok(courseTeacherService.courses(CurrentUserUtil.getUserId()));
    }

    @Operation(summary = "我的课程下请假的学生的")
    @GetMapping("leaves")
    public Result<List<TeacherLeaveResponseDTO>> leaves() {
        return Result.ok(courseTeacherService.leaveStudents(CurrentUserUtil.getUserId()));
    }
}
