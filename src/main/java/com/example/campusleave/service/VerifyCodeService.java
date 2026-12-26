package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.entity.VerifyCode;
import com.example.campusleave.exception.BusinessException;
import com.example.campusleave.mapper.VerifyCodeMapper;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class VerifyCodeService {

    public static final String SCENE_RESET_PASSWORD = "RESET_PASSWORD";
    public static final String SCENE_LOGIN = "LOGIN";

    private static final int EXPIRE_MINUTES = 5;
    private static final int RESEND_SECONDS = 60;
    private static final int MAX_DAILY_SENDS = 5;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Resource
    private VerifyCodeMapper verifyCodeMapper;

    @Resource
    private PasswordEncoder passwordEncoder;

    public String send(String scene, String target) {
        LocalDateTime now = LocalDateTime.now();

        // 仅保留近一天的记录：既支撑当日发送次数统计，又避免表无限增长
        verifyCodeMapper.delete(new LambdaQueryWrapper<VerifyCode>()
                .eq(VerifyCode::getTarget, target)
                .eq(VerifyCode::getScene, scene)
                .lt(VerifyCode::getCreateTime, now.minusDays(1)));

        Long todayCount = verifyCodeMapper.selectCount(new LambdaQueryWrapper<VerifyCode>()
                .eq(VerifyCode::getTarget, target)
                .eq(VerifyCode::getScene, scene)
                .ge(VerifyCode::getCreateTime, now.toLocalDate().atStartOfDay()));
        if (todayCount != null && todayCount >= MAX_DAILY_SENDS) {
            throw new BusinessException("今日验证码获取次数已达上限，请明天再试");
        }

        String code = String.format("%06d", RANDOM.nextInt(1000000));
        VerifyCode record = new VerifyCode();
        record.setTarget(target);
        record.setScene(scene);
        record.setCode(passwordEncoder.encode(code));
        record.setUsed(0);
        record.setExpireTime(now.plusMinutes(EXPIRE_MINUTES));
        record.setCreateTime(now);

        // 重发间隔由数据库条件插入保证原子性，并发重复请求只有一条能插入
        if (verifyCodeMapper.insertIfNoRecent(record, now.minusSeconds(RESEND_SECONDS)) == 0) {
            throw new BusinessException("验证码发送过于频繁，请稍后再试");
        }
        return code;
    }

    public void verify(String scene, String target, String code) {
        VerifyCode record = verifyCodeMapper.selectOne(new LambdaQueryWrapper<VerifyCode>()
                .eq(VerifyCode::getTarget, target)
                .eq(VerifyCode::getScene, scene)
                .orderByDesc(VerifyCode::getId)
                .last("LIMIT 1"));
        if (record == null) {
            throw new BusinessException("请先获取验证码");
        }
        if (record.getUsed() != null && record.getUsed() == 1) {
            throw new BusinessException("验证码已使用，请重新获取");
        }
        if (record.getExpireTime() == null || record.getExpireTime().isBefore(LocalDateTime.now())) {
            throw new BusinessException("验证码已过期，请重新获取");
        }
        if (!passwordEncoder.matches(code == null ? "" : code.trim(), record.getCode())) {
            throw new BusinessException("验证码错误");
        }
        if (verifyCodeMapper.markUsed(record.getId()) == 0) {
            throw new BusinessException("验证码已使用或已过期，请重新获取");
        }
    }
}
