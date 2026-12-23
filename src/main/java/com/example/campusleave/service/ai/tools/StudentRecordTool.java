package com.example.campusleave.service.ai.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.entity.User;
import com.example.campusleave.mapper.LeaveApplicationMapper;
import com.example.campusleave.mapper.UserMapper;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StudentRecordTool {

    private static final Logger log = LoggerFactory.getLogger(StudentRecordTool.class);

    @Resource
    private LeaveApplicationMapper leaveApplicationMapper;
    @Resource
    private UserMapper userMapper;

    @Tool("查询学生的历史请假记录，了解该学生过去的请假情况和审核结果。需要传入学生用户ID。")
    public String getStudentHistory(Long studentId) {
        log.info("[Tool] getStudentHistory 被调用, studentId={}", studentId);
        try {
            User user = userMapper.selectById(studentId);
            if (user == null) {
                return "未找到学生信息（ID=" + studentId + "）";
            }

            List<LeaveApplication> leaves = leaveApplicationMapper.selectList(
                    new LambdaQueryWrapper<LeaveApplication>()
                            .eq(LeaveApplication::getUserId, studentId)
                            .orderByDesc(LeaveApplication::getCreateTime)
                            .last("LIMIT 5"));

            StringBuilder sb = new StringBuilder();
            sb.append("学生：").append(user.getRealName()).append("（").append(user.getUsername()).append("）\n");
            sb.append("历史请假记录（最近").append(leaves.size()).append("条）：\n");

            for (LeaveApplication leave : leaves) {
                sb.append("- [ID:").append(leave.getId())
                        .append("] 类型：").append(leave.getLeaveType())
                        .append(" 状态：").append(leave.getStatus())
                        .append(" 时间：").append(leave.getStartTime())
                        .append(" ~ ").append(leave.getEndTime())
                        .append("\n");
            }

            return sb.toString();
        } catch (Exception e) {
            log.warn("[Tool] getStudentHistory 查询失败: {}", e.getMessage());
            return "学生记录查询失败：" + e.getMessage();
        }
    }
}
