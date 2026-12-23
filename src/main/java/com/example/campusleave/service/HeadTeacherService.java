package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campusleave.dto.response.PageResponseDTO;
import com.example.campusleave.dto.response.TeacherLeaveResponseDTO;
import com.example.campusleave.entity.ClassInfo;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.entity.User;
import com.example.campusleave.enumclass.LeaveStatus;
import com.example.campusleave.mapper.LeaveApplicationMapper;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.service.convert.LeaveConvert;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class HeadTeacherService {

    @Resource
    private CourseService courseService;
    @Resource
    private UserMapper userMapper;
    @Resource
    private LeaveApplicationMapper leaveApplicationMapper;

    public ClassInfo myClass(Long headTeacherId) {
        return courseService.currentClass(headTeacherId);
    }

    public List<User> students(Long headTeacherId) {
        ClassInfo classInfo = courseService.currentClass(headTeacherId);
        return userMapper.selectList(new LambdaQueryWrapper<User>()
                .eq(User::getClassId, classInfo.getId())
                .eq(User::getRole, "student")
                .orderByAsc(User::getUsername));
    }

    public PageResponseDTO<TeacherLeaveResponseDTO> leaves(Long headTeacherId, Integer pageNum,
                                                          Integer pageSize, String status) {
        ClassInfo classInfo = courseService.currentClass(headTeacherId);
        List<Long> studentIds = students(headTeacherId).stream()
                .map(User::getId).collect(Collectors.toList());
        if (studentIds.isEmpty()) {
            return PageResponseDTO.of(0L, pageNum, pageSize, List.of());
        }
        Page<LeaveApplication> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<LeaveApplication> wrapper = new LambdaQueryWrapper<LeaveApplication>()
                .in(LeaveApplication::getUserId, studentIds)
                .eq(StringUtils.hasText(status), LeaveApplication::getStatus, status)
                .orderByDesc(LeaveApplication::getCreateTime);
        Page<LeaveApplication> result = leaveApplicationMapper.selectPage(page, wrapper);
        Map<Long, User> users = userMapper.selectBatchIds(studentIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<TeacherLeaveResponseDTO> list = result.getRecords().stream()
                .map(leave -> toDTO(leave, users.get(leave.getUserId()), null, null))
                .collect(Collectors.toList());
        return PageResponseDTO.of(result.getTotal(), pageNum, pageSize, list);
    }

    public TeacherLeaveResponseDTO toDTO(LeaveApplication leave, User student, String courseName, String courseTime) {
        return TeacherLeaveResponseDTO.builder()
                .id(leave.getId())
                .userId(leave.getUserId())
                .studentName(student != null ? student.getRealName() : null)
                .username(student != null ? student.getUsername() : null)
                .leaveType(leave.getLeaveType())
                .startTime(leave.getStartTime())
                .endTime(leave.getEndTime())
                .days(LeaveConvert.calculateDays(leave.getStartTime(), leave.getEndTime()))
                .status(leave.getStatus())
                .statusText(statusText(leave.getStatus()))
                .adminOpinion(leave.getAdminOpinion())
                .courseName(courseName)
                .courseTime(courseTime)
                .createTime(leave.getCreateTime())
                .build();
    }

    public String statusText(String status) {
        try {
            return LeaveStatus.valueOf(status).getDescription();
        } catch (Exception e) {
            return status;
        }
    }
}
