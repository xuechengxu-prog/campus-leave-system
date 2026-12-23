package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.campusleave.common.ResultCode;
import com.example.campusleave.dto.command.LeaveCreateCommandDTO;
import com.example.campusleave.dto.response.LeaveAttachmentDTO;
import com.example.campusleave.dto.response.LeaveResponseDTO;
import com.example.campusleave.dto.response.LeaveStatsResponseDTO;
import com.example.campusleave.dto.response.PageResponseDTO;
import com.example.campusleave.entity.LeaveApplication;
import com.example.campusleave.entity.LeaveFile;
import com.example.campusleave.entity.User;
import com.example.campusleave.enumclass.LeaveStatus;
import com.example.campusleave.event.LeaveCreatedEvent;
import com.example.campusleave.exception.BusinessException;
import com.example.campusleave.mapper.LeaveApplicationMapper;
import com.example.campusleave.mapper.LeaveFileMapper;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.service.convert.LeaveConvert;
import jakarta.annotation.Resource;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class LeaveService {

    @Resource
    private LeaveApplicationMapper leaveApplicationMapper;
    @Resource
    private LeaveFileMapper leaveFileMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private ApplicationEventPublisher eventPublisher;

    @Transactional
    public LeaveResponseDTO createLeave(LeaveCreateCommandDTO dto, Long userId) {
        LocalDateTime start = LeaveConvert.parseDateTime(dto.getStartTime());
        LocalDateTime end = LeaveConvert.parseDateTime(dto.getEndTime());
        if (start == null || end == null) {
            throw new BusinessException(ResultCode.LEAVE_TIME_INVALID, "请假时间格式不正确");
        }
        if (!end.isAfter(start)) {
            throw new BusinessException(ResultCode.LEAVE_TIME_INVALID);
        }

        LeaveApplication leave = LeaveConvert.commandToEntity(dto, userId);
        leaveApplicationMapper.insert(leave);

        if (dto.getAttachments() != null) {
            for (var item : dto.getAttachments()) {
                if (item.getFileName() == null || item.getFileUrl() == null) {
                    continue;
                }
                leaveFileMapper.insert(LeaveFile.builder()
                        .leaveId(leave.getId())
                        .fileName(item.getFileName())
                        .fileUrl(item.getFileUrl())
                        .createTime(LocalDateTime.now())
                        .build());
            }
        }

        User user = userMapper.selectById(userId);
        final Long leaveId = leave.getId();
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                eventPublisher.publishEvent(new LeaveCreatedEvent(leaveId));
            }
        });
        return LeaveConvert.entityToResponse(leave, user != null ? user.getRealName() : null, loadAttachments(leave.getId()));
    }

    public PageResponseDTO<LeaveResponseDTO> getLeavePage(Long userId, Integer pageNum, Integer pageSize) {
        Page<LeaveApplication> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<LeaveApplication> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LeaveApplication::getUserId, userId)
                .orderByDesc(LeaveApplication::getCreateTime);
        Page<LeaveApplication> result = leaveApplicationMapper.selectPage(page, wrapper);
        User user = userMapper.selectById(userId);
        String studentName = user != null ? user.getRealName() : null;
        List<LeaveResponseDTO> list = result.getRecords().stream()
                .map(item -> LeaveConvert.entityToResponse(item, studentName, null))
                .collect(Collectors.toList());
        return PageResponseDTO.of(result.getTotal(), pageNum, pageSize, list);
    }

    public LeaveResponseDTO getLeaveById(Long leaveId, Long userId) {
        LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
        if (leave == null) {
            throw new BusinessException(ResultCode.LEAVE_NOT_EXIST);
        }
        if (!leave.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        User user = userMapper.selectById(leave.getUserId());
        return LeaveConvert.entityToResponse(leave, user != null ? user.getRealName() : null,
                loadAttachments(leaveId));
    }

    public LeaveStatsResponseDTO getStats(Long userId) {
        List<LeaveApplication> list = leaveApplicationMapper.selectList(
                new LambdaQueryWrapper<LeaveApplication>().eq(LeaveApplication::getUserId, userId));
        return buildStats(list);
    }

    public List<LeaveAttachmentDTO> loadAttachments(Long leaveId) {
        List<LeaveFile> files = leaveFileMapper.selectList(
                new LambdaQueryWrapper<LeaveFile>().eq(LeaveFile::getLeaveId, leaveId));
        if (files == null) {
            return Collections.emptyList();
        }
        return files.stream()
                .map(file -> LeaveAttachmentDTO.builder()
                        .fileName(file.getFileName())
                        .fileUrl(file.getFileUrl())
                        .build())
                .collect(Collectors.toList());
    }

    public static LeaveStatsResponseDTO buildStats(List<LeaveApplication> list) {
        long pending = 0;
        long waitHuman = 0;
        long passed = 0;
        long rejected = 0;
        long needMaterial = 0;
        long today = 0;
        double totalDays = 0;
        LocalDate now = LocalDate.now();
        for (LeaveApplication item : list) {
            String status = item.getStatus();
            if (LeaveStatus.WAIT_AI.getCode().equals(status)
                    || LeaveStatus.AI_RUNNING.getCode().equals(status)) {
                pending++;
            } else if (LeaveStatus.NEED_MATERIAL.getCode().equals(status)) {
                needMaterial++;
                pending++;
            } else if (LeaveStatus.WAIT_HUMAN.getCode().equals(status)) {
                waitHuman++;
                pending++;
            } else if (LeaveStatus.PASS.getCode().equals(status)
                    || LeaveStatus.ON_LEAVE.getCode().equals(status)) {
                passed++;
            } else if (LeaveStatus.REJECT.getCode().equals(status)) {
                rejected++;
            }
            if (item.getCreateTime() != null && now.equals(item.getCreateTime().toLocalDate())) {
                today++;
            }
            totalDays += LeaveConvert.calculateDays(item.getStartTime(), item.getEndTime());
        }
        return LeaveStatsResponseDTO.builder()
                .total(list.size())
                .pending(pending)
                .waitHuman(waitHuman)
                .passed(passed)
                .rejected(rejected)
                .needMaterial(needMaterial)
                .today(today)
                .totalDays(Math.round(totalDays * 10) / 10.0)
                .build();
    }

    public void checkViewPermission(Long leaveId, Long userId, boolean admin) {
        LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
        if (leave == null) {
            throw new BusinessException(ResultCode.LEAVE_NOT_EXIST);
        }
        if (!admin && !leave.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
    }

    public void retryAi(Long leaveId, Long userId) {
        LeaveApplication leave = leaveApplicationMapper.selectById(leaveId);
        if (leave == null) {
            throw new BusinessException(ResultCode.LEAVE_NOT_EXIST);
        }
        if (!leave.getUserId().equals(userId)) {
            throw new BusinessException(ResultCode.FORBIDDEN);
        }
        if (LeaveStatus.AI_RUNNING.getCode().equals(leave.getStatus())) {
            throw new BusinessException(ResultCode.LEAVE_STATUS_NOT_ALLOWED, "AI 正在处理中，请稍后再试");
        }
        eventPublisher.publishEvent(new LeaveCreatedEvent(leaveId));
    }
}
