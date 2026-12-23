package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.dto.response.NotificationResponseDTO;
import com.example.campusleave.entity.ClassInfo;
import com.example.campusleave.entity.Course;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.entity.Notification;
import com.example.campusleave.entity.User;
import com.example.campusleave.mapper.ClassInfoMapper;
import com.example.campusleave.mapper.CourseMapper;
import com.example.campusleave.mapper.NotificationMapper;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.service.convert.LeaveConvert;
import com.example.campusleave.util.CourseTimeUtil;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Resource
    private NotificationMapper notificationMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private CourseMapper courseMapper;
    @Resource
    private ClassInfoMapper classInfoMapper;

    @Value("${semester.start-date:2026-09-01}")
    private String semesterStartText;

    public List<NotificationResponseDTO> list(Long userId, int limit) {
        List<Notification> list = notificationMapper.selectList(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getReceiverId, userId)
                .orderByDesc(Notification::getCreateTime)
                .last("limit " + Math.max(1, Math.min(limit, 100))));
        return list.stream().map(this::toDTO).collect(Collectors.toList());
    }

    public long unreadCount(Long userId) {
        return notificationMapper.selectCount(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getReceiverId, userId)
                .eq(Notification::getIsRead, 0));
    }

    public void markRead(Long id, Long userId) {
        Notification n = notificationMapper.selectById(id);
        if (n != null && n.getReceiverId().equals(userId)) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
    }

    public void markAllRead(Long userId) {
        List<Notification> list = notificationMapper.selectList(new LambdaQueryWrapper<Notification>()
                .eq(Notification::getReceiverId, userId)
                .eq(Notification::getIsRead, 0));
        for (Notification n : list) {
            n.setIsRead(1);
            notificationMapper.updateById(n);
        }
    }

    /**
     * 辅导员审批通过后：学生状态改为请假中，通知班主任与受影响课程的任课老师。
     */
    public void notifyLeaveApproved(LeaveApplication leave) {
        try {
            User student = userMapper.selectById(leave.getUserId());
            if (student == null || student.getClassId() == null) {
                return;
            }
            ClassInfo classInfo = classInfoMapper.selectById(student.getClassId());
            LocalDateTime start = LeaveConvert.parseDateTime(leave.getStartTime());
            LocalDateTime end = LeaveConvert.parseDateTime(leave.getEndTime());
            LocalDate semesterStart = LocalDate.parse(semesterStartText);

            if (classInfo != null && classInfo.getHeadTeacherId() != null) {
                Notification n = new Notification();
                n.setReceiverId(classInfo.getHeadTeacherId());
                n.setType("LEAVE_NOTICE");
                n.setTitle("学生请假审批通过");
                n.setContent(student.getRealName() + "（" + student.getUsername() + "）提交的"
                        + leave.getLeaveType() + "申请已通过辅导员审批，时间 "
                        + leave.getStartTime() + " 至 " + leave.getEndTime() + "，状态更新为请假中。");
                n.setLeaveId(leave.getId());
                n.setIsRead(0);
                n.setCreateTime(LocalDateTime.now());
                notificationMapper.insert(n);
            }

            Long classId = student.getClassId();
            List<Course> courses = courseMapper.selectList(new LambdaQueryWrapper<Course>()
                    .eq(Course::getClassId, classId));
            Map<Long, String> notified = new HashMap<>();
            for (Course course : courses) {
                Optional<LocalDate> matched = CourseTimeUtil.matchDate(course, start, end, semesterStart);
                if (matched.isEmpty() || course.getTeacherId() == null) {
                    continue;
                }
                if (notified.containsKey(course.getTeacherId())) {
                    continue;
                }
                notified.put(course.getTeacherId(), course.getCourseName());
                Notification n = new Notification();
                n.setReceiverId(course.getTeacherId());
                n.setType("COURSE_LEAVE");
                n.setTitle("课程请假提醒");
                n.setContent("学生 " + student.getRealName() + "（" + student.getUsername() + "）在您的课程《"
                        + course.getCourseName() + "》请假，时间 " + matched.get() + " 第"
                        + course.getStartSection() + "-" + course.getEndSection() + "节"
                        + (course.getLocation() != null ? "，地点 " + course.getLocation() : "") + "。");
                n.setLeaveId(leave.getId());
                n.setCourseId(course.getId());
                n.setIsRead(0);
                n.setCreateTime(LocalDateTime.now());
                notificationMapper.insert(n);
            }
            log.info("请假审批通知已发送, leaveId={}", leave.getId());
        } catch (Exception e) {
            log.warn("请假审批通知发送失败, leaveId={}: {}", leave.getId(), e.getMessage());
        }
    }

    /**
     * 某班级中与课程时间重叠的已通过请假（供任课老师查看）。
     */
    public List<LeaveApplication> matchedLeaves(Course course, List<LeaveApplication> leaves) {
        LocalDate semesterStart = LocalDate.parse(semesterStartText);
        List<LeaveApplication> result = new ArrayList<>();
        for (LeaveApplication leave : leaves) {
            LocalDateTime start = LeaveConvert.parseDateTime(leave.getStartTime());
            LocalDateTime end = LeaveConvert.parseDateTime(leave.getEndTime());
            if (CourseTimeUtil.matchDate(course, start, end, semesterStart).isPresent()) {
                result.add(leave);
            }
        }
        return result;
    }

    private NotificationResponseDTO toDTO(Notification n) {
        return NotificationResponseDTO.builder()
                .id(n.getId())
                .type(n.getType())
                .title(n.getTitle())
                .content(n.getContent())
                .leaveId(n.getLeaveId())
                .courseId(n.getCourseId())
                .isRead(n.getIsRead())
                .createTime(n.getCreateTime() == null ? null
                        : n.getCreateTime().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .build();
    }
}
