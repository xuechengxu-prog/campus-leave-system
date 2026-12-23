package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.dto.response.CourseResponseDTO;
import com.example.campusleave.dto.response.PageResponseDTO;
import com.example.campusleave.dto.response.TeacherLeaveResponseDTO;
import com.example.campusleave.entity.ClassInfo;
import com.example.campusleave.entity.User;
import com.example.campusleave.service.CourseService;
import com.example.campusleave.service.HeadTeacherService;
import com.example.campusleave.util.CurrentUserUtil;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "HeadTeacher", description = "班主任相关接口")
@RestController
@RequestMapping("/api/v1/head")
@PreAuthorize("hasAuthority('head_teacher')")
public class HeadTeacherController {

    @Resource
    private HeadTeacherService headTeacherService;
    @Resource
    private CourseService courseService;

    @Operation(summary = "我的班级")
    @GetMapping("class")
    public Result<Map<String, Object>> myClass() {
        ClassInfo classInfo = headTeacherService.myClass(CurrentUserUtil.getUserId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", classInfo.getId());
        data.put("className", classInfo.getClassName());
        data.put("grade", classInfo.getGrade());
        return Result.ok(data);
    }

    @Operation(summary = "本班学生列表")
    @GetMapping("students")
    public Result<List<Map<String, Object>>> students() {
        List<Map<String, Object>> list = headTeacherService.students(CurrentUserUtil.getUserId()).stream()
                .map(this::toStudentMap)
                .toList();
        return Result.ok(list);
    }

    @Operation(summary = "本班请假记录")
    @GetMapping("leaves")
    public Result<PageResponseDTO<TeacherLeaveResponseDTO>> leaves(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(required = false) String status) {
        return Result.ok(headTeacherService.leaves(CurrentUserUtil.getUserId(), pageNum, pageSize, status));
    }

    @Operation(summary = "本班课表")
    @GetMapping("courses")
    public Result<List<CourseResponseDTO>> courses() {
        ClassInfo classInfo = headTeacherService.myClass(CurrentUserUtil.getUserId());
        return Result.ok(courseService.listByClass(classInfo.getId()));
    }

    @Operation(summary = "导入课表（CSV/Excel）")
    @PostMapping("course/import")
    public Result<Map<String, Object>> importCourses(@RequestParam("file") MultipartFile file) {
        return Result.ok(courseService.importCourses(file, CurrentUserUtil.getUserId()));
    }

    @Operation(summary = "删除课程")
    @DeleteMapping("course/{id}")
    public Result<Void> deleteCourse(@PathVariable Long id) {
        courseService.delete(id, CurrentUserUtil.getUserId());
        return Result.ok();
    }

    private Map<String, Object> toStudentMap(User user) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", user.getId());
        item.put("username", user.getUsername());
        item.put("realName", user.getRealName());
        item.put("gender", user.getGender());
        item.put("status", user.getStatus());
        return item;
    }
}
