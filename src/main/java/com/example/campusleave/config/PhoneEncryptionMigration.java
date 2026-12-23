package com.example.campusleave.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.entity.User;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.util.SensitiveDataUtil;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时把历史明文手机号迁移为 AES 密文，并补齐查询哈希，重复执行安全。
 */
@Component
public class PhoneEncryptionMigration implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PhoneEncryptionMigration.class);

    @Resource
    private UserMapper userMapper;

    @Override
    public void run(String... args) {
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                .isNotNull(User::getPhone).ne(User::getPhone, ""));
        int migrated = 0;
        for (User user : users) {
            try {
                String stored = user.getPhone();
                String plain = SensitiveDataUtil.decrypt(stored);
                String hash = SensitiveDataUtil.phoneHash(plain);
                if (!stored.startsWith("AES:") || !hash.equals(user.getPhoneHash())) {
                    user.setPhone(SensitiveDataUtil.encrypt(plain));
                    user.setPhoneHash(hash);
                    userMapper.updateById(user);
                    migrated++;
                }
            } catch (Exception e) {
                log.warn("用户 {} 的手机号加密迁移失败: {}", user.getId(), e.getMessage());
            }
        }
        if (migrated > 0) {
            log.info("手机号加密迁移完成，共处理 {} 条记录", migrated);
        }
    }
}
