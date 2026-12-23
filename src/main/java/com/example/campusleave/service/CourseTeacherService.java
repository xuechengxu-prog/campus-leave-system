package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.dto.response.CourseResponseDTO;
import com.example.campusleave.dto.response.TeacherLeaveResponseDTO;
import com.example.campusleave.entity.Course;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.entity.User;
import com.example.campusleave.enumclass.LeaveStatus;
import com.example.campusleave.mapper.CourseMapper;
import com.example.campusleave.mapper.LeaveApplicationMapper;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.util.CourseTimeUtil;
import jakarta.annotation.Resource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CourseTeacherService {

    @Resource
    private CourseMapper courseMapper;
    @Resource
    private LeaveApplicationMapper leaveApplicationMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private CourseService courseService;
    @Resource
    private HeadTeacherService headTeacherService;

    @Value("${semester.start-date:2026-09-01}")
    private String semesterStartText;

    public List<CourseResponseDTO> courses(Long teacherId) {
        return courseService.listByTeacher(teacherId);
    }

    public List<TeacherLeaveResponseDTO> leaveStudents(Long teacherId) {
        List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                .eq(Course::getTeacherId, teacherId));
        List<TeacherLeaveResponseDTO> result = new ArrayList<>();
        LocalDate semesterStart = LocalDate.parse(semesterStartText);
        for (Course course : courses) {
            List<User> students = userMapper.selectList(new LambdaQueryWrapper<User>()
                    .eq(User::getClassId, course.getClassId())
                    .eq(User::getRole, "student"));
            if (students.isEmpty()) {
                continue;
            }
            Map<Long, User> userMap = students.stream()
                    .collect(Collectors.toMap(User::getId, Function.identity()));
            List<LeaveApplication> leaves = leaveApplicationMapper.selectList(
                    new LambdaQueryWrapper<LeaveApplication>()
                            .in(LeaveApplication::getUserId, userMap.keySet())
                            .in(LeaveApplication::getStatus, LeaveStatus.PASS.getCode(),
                                    LeaveStatus.ON_LEAVE.getCode())
                            .orderByDesc(LeaveApplication::getCreateTime));
            for (LeaveApplication leave : leaves) {
                var matched = CourseTimeUtil.matchDate(course,
                        com.example.campusleave.service.convert.LeaveConvert.parseDateTime(leave.getStartTime()),
                        com.example.campusleave.service.convert.LeaveConvert.parseDateTime(leave.getEndTime()),
                        semesterStart);
                if (matched.isEmpty()) {
                    continue;
                }
                String courseTime = matched.get() + " 第" + course.getStartSection()
                        + "-" + course.getEndSection() + "节";
                result.add(headTeacherService.toDTO(leave, userMap.get(leave.getUserId()),
                        course.getCourseName(), courseTime));
            }
        }
        result.sort(Comparator.comparing(TeacherLeaveResponseDTO::getCreateTime,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return result;
    }
}
