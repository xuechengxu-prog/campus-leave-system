package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.entity.VerifyCode;
import com.example.campusleave.exception.BusinessException;
import com.example.campusleave.mapper.VerifyCodeMapper;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class VerifyCodeService {

    public static final String SCENE_RESET_PASSWORD = "RESET_PASSWORD";
    public static final String SCENE_LOGIN = "LOGIN";

    private static final int EXPIRE_MINUTES = 5;
    private static final int RESEND_SECONDS = 60;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Resource
    private VerifyCodeMapper verifyCodeMapper;

    public String send(String scene, String target) {
        LocalDateTime now = LocalDateTime.now();
        VerifyCode latest = verifyCodeMapper.selectOne(new LambdaQueryWrapper<VerifyCode>()
                .eq(VerifyCode::getTarget, target)
                .eq(VerifyCode::getScene, scene)
                .orderByDesc(VerifyCode::getId)
                .last("LIMIT 1"));
        if (latest != null && latest.getCreateTime() != null
                && latest.getCreateTime().plusSeconds(RESEND_SECONDS).isAfter(now)) {
            throw new BusinessException("验证码发送过于频繁，请稍后再试");
        }
        String code = String.format("%06d", RANDOM.nextInt(1000000));
        VerifyCode record = new VerifyCode();
        record.setTarget(target);
        record.setScene(scene);
        record.setCode(code);
        record.setUsed(0);
        record.setExpireTime(now.plusMinutes(EXPIRE_MINUTES));
        record.setCreateTime(now);
        verifyCodeMapper.insert(record);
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
        if (!record.getCode().equals(code == null ? "" : code.trim())) {
            throw new BusinessException("验证码错误");
        }
        record.setUsed(1);
        verifyCodeMapper.updateById(record);
    }

    public void throttleCheck(String scene, String target) {
        // 预留扩展点：按账号限制每日发送次数
    }
}
