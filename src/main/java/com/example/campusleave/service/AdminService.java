package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campusleave.common.ResultCode;
import com.example.campusleave.dto.command.LeaveReviewCommandDTO;
import com.example.campusleave.dto.command.UserUpdateCommandDTO;
import com.example.campusleave.dto.response.LeaveResponseDTO;
import com.example.campusleave.dto.response.LeaveStatsResponseDTO;
import com.example.campusleave.dto.response.PageResponseDTO;
import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.dto.response.UserStatusResponseDTO;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.entity.AgentLog;
import com.example.campusleave.entity.LeaveFile;
import com.example.campusleave.entity.WorkflowCheckpoint;
import com.example.campusleave.entity.User;
import com.example.campusleave.enumclass.LeaveStatus;
import com.example.campusleave.event.LeaveReviewedEvent;
import com.example.campusleave.exception.BusinessException;
import com.example.campusleave.mapper.LeaveApplicationMapper;
import com.example.campusleave.mapper.AgentLogMapper;
import com.example.campusleave.mapper.LeaveFileMapper;
import com.example.campusleave.mapper.WorkflowCheckpointMapper;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.service.convert.LeaveConvert;
import com.example.campusleave.service.convert.UserConvert;
import com.example.campusleave.util.CurrentUserUtil;
import com.example.campusleave.util.SensitiveDataUtil;
import jakarta.annotation.Resource;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class AdminService {

    @Resource
    private UserMapper userMapper;
    @Resource
    private LeaveApplicationMapper leaveApplicationMapper;
    @Resource
    private LeaveFileMapper leaveFileMapper;
    @Resource
    private AgentLogMapper agentLogMapper;
    @Resource
    private WorkflowCheckpointMapper workflowCheckpointMapper;
    @Resource
    private LeaveService leaveService;
    @Resource
    private ApplicationEventPublisher eventPublisher;

    public PageResponseDTO<UserDetailResponseDTO> getUserPage(Integer pageNum, Integer pageSize,
                                                              String username, String realName,
                                                              String phone, String role, Integer status) {
        Page<User> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(StringUtils.hasText(username), User::getUsername, username)
                .like(StringUtils.hasText(realName), User::getRealName, realName)
                .eq(StringUtils.hasText(phone), User::getPhoneHash,
                        StringUtils.hasText(phone) ? SensitiveDataUtil.phoneHash(phone) : null)
                .eq(StringUtils.hasText(role), User::getRole, role)
                .eq(status != null, User::getStatus, status)
                .orderByDesc(User::getCreateTime);
        Page<User> result = userMapper.selectPage(page, wrapper);
        List<UserDetailResponseDTO> list = result.getRecords().stream()
                .map(UserConvert::entityToUserDetailResponseDTO)
                .collect(Collectors.toList());
        return PageResponseDTO.of(result.getTotal(), pageNum, pageSize, list);
    }

    public UserDetailResponseDTO getUserById(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        return UserConvert.entityToUserDetailResponseDTO(user);
    }

    @Transactional
    public UserDetailResponseDTO updateUser(UserUpdateCommandDTO dto) {
        User user = userMapper.selectById(dto.getId());
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        if (dto.getRealName() != null) user.setRealName(dto.getRealName());
        if (dto.getPhone() != null && !dto.getPhone().isBlank()) {
            String currentPhone = SensitiveDataUtil.decrypt(user.getPhone());
            if (!dto.getPhone().equals(currentPhone)) {
                String hash = SensitiveDataUtil.phoneHash(dto.getPhone());
                Long exists = userMapper.selectCount(new LambdaQueryWrapper<User>()
                        .eq(User::getPhoneHash, hash)
                        .ne(User::getId, dto.getId()));
                if (exists != null && exists > 0) {
                    throw new BusinessException(ResultCode.PHONE_EXIST);
                }
                user.setPhone(SensitiveDataUtil.encrypt(dto.getPhone()));
                user.setPhoneHash(hash);
            }
        }
        if (dto.getEmail() != null) user.setEmail(dto.getEmail());
        if (dto.getRole() != null) user.setRole(dto.getRole());
        if (dto.getStatus() != null) user.setStatus(dto.getStatus());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        return UserConvert.entityToUserDetailResponseDTO(user);
    }
    @Transactional
    public void deleteUser(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        if (id.equals(CurrentUserUtil.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "不能删除当前登录的账号");
        }
        if ("admin".equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "管理员账号不允许删除");
        }
        Long pendingCount = leaveApplicationMapper.selectCount(
                new LambdaQueryWrapper<LeaveApplication>()
                        .eq(LeaveApplication::getUserId, id)
                        .eq(LeaveApplication::getStatus, LeaveStatus.WAIT_HUMAN.getCode()));
        if (pendingCount != null && pendingCount > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该用户存在待人工审核的请假记录，不能删除");
        }
        List<Long> leaveIds = leaveApplicationMapper.selectList(new LambdaQueryWrapper<LeaveApplication>()
                        .eq(LeaveApplication::getUserId, id))
                .stream().map(LeaveApplication::getId).collect(Collectors.toList());
        if (!leaveIds.isEmpty()) {
            leaveFileMapper.delete(new LambdaQueryWrapper<LeaveFile>().in(LeaveFile::getLeaveId, leaveIds));
            agentLogMapper.delete(new LambdaQueryWrapper<AgentLog>().in(AgentLog::getLeaveId, leaveIds));
            workflowCheckpointMapper.delete(new LambdaQueryWrapper<WorkflowCheckpoint>()
                    .in(WorkflowCheckpoint::getLeaveId, leaveIds));
            leaveApplicationMapper.deleteBatchIds(leaveIds);
        }
        userMapper.deleteById(id);
    }

    @Transactional
    public UserStatusResponseDTO toggleUserStatus(Long id) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        user.setStatus(user.getStatus() == 1 ? 0 : 1);
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);
        return UserStatusResponseDTO.builder()
                .id(user.getId())
                .username(user.getUsername())
                .status(user.getStatus())
                .updateTime(user.getUpdateTime())
                .build();
    }

    public PageResponseDTO<LeaveResponseDTO> getLeavePage(Integer pageNum, Integer pageSize,
                                                           String status, String leaveType, String studentName) {
        Page<LeaveApplication> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<LeaveApplication> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(studentName)) {
            List<Long> userIds = userMapper.selectList(new LambdaQueryWrapper<User>()
                            .like(User::getRealName, studentName)
                            .or()
                            .like(User::getUsername, studentName))
                    .stream().map(User::getId).collect(Collectors.toList());
            if (userIds.isEmpty()) {
                return PageResponseDTO.of(0L, pageNum, pageSize, List.of());
            }
            wrapper.in(LeaveApplication::getUserId, userIds);
        }
        wrapper.eq(StringUtils.hasText(status), LeaveApplication::getStatus, status)
                .eq(StringUtils.hasText(leaveType), LeaveApplication::getLeaveType, leaveType)
                .orderByDesc(LeaveApplication::getCreateTime);
        Page<LeaveApplication> result = leaveApplicationMapper.selectPage(page, wrapper);

        List<Long> ids = result.getRecords().stream().map(LeaveApplication::getUserId).distinct().collect(Collectors.toList());
        Map<Long, User> users = ids.isEmpty() ? Map.of() : userMapper.selectBatchIds(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity()));
        List<LeaveResponseDTO> list = result.getRecords().stream()
                .map(item -> {
                    User user = users.get(item.getUserId());
                    return LeaveConvert.entityToResponse(item, user != null ? user.getRealName() : null, null);
                })
                .collect(Collectors.toList());
        return PageResponseDTO.of(result.getTotal(), pageNum, pageSize, list);
    }

    public LeaveResponseDTO getLeaveDetail(Long id) {
        LeaveApplication leave = leaveApplicationMapper.selectById(id);
        if (leave == null) {
            throw new BusinessException(ResultCode.LEAVE_NOT_EXIST);
        }
        User user = userMapper.selectById(leave.getUserId());
        return LeaveConvert.entityToResponse(leave, user != null ? user.getRealName() : null,
                leaveService.loadAttachments(id));
    }

    @Transactional
    public LeaveResponseDTO reviewLeave(Long leaveId, LeaveReviewCommandDTO dto) {
        LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
        if (leave == null) {
            throw new BusinessException(ResultCode.LEAVE_NOT_EXIST);
        }
        if (!LeaveStatus.WAIT_HUMAN.getCode().equals(leave.getStatus())) {
            throw new BusinessException(ResultCode.LEAVE_STATUS_NOT_ALLOWED, "仅待人工审核的请假单可以审核");
        }
        String action = dto.getAction().toUpperCase();
        if ("REJECT".equals(action) && !StringUtils.hasText(dto.getAdminOpinion())) {
            throw new BusinessException("驳回时必须填写审核意见");
        }
        leave.setAdminOpinion(dto.getAdminOpinion());
        if ("APPROVE".equals(action) || "RESUME".equals(action)) {
            leave.setStatus(LeaveStatus.AI_RUNNING.getCode());
            leave.setReviewTime(LocalDateTime.now());
            leave.setUpdateTime(LocalDateTime.now());
            leaveApplicationMapper.updateById(leave);
            final String opinion = dto.getAdminOpinion();
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    eventPublisher.publishEvent(new LeaveReviewedEvent(leaveId, opinion));
                }
            });
        } else if ("REJECT".equals(action)) {
            leave.setStatus(LeaveStatus.REJECT.getCode());
            leave.setReviewTime(LocalDateTime.now());
            leave.setUpdateTime(LocalDateTime.now());
            leaveApplicationMapper.updateById(leave);
        } else {
            throw new BusinessException("不支持的审核结果：" + dto.getAction());
        }

        User user = userMapper.selectById(leave.getUserId());
        return LeaveConvert.entityToResponse(leave, user != null ? user.getRealName() : null,
                leaveService.loadAttachments(leaveId));
    }

    public LeaveStatsResponseDTO getLeaveStats() {
        return LeaveService.buildStats(leaveApplicationMapper.selectList(new LambdaQueryWrapper<>()));
    }
}
