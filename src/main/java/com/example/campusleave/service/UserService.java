package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.common.ResultCode;
import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.entity.User;
import com.example.campusleave.exception.BusinessException;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.service.convert.UserConvert;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    @Resource
    private UserMapper userMapper;

    public UserDetailResponseDTO getUserById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        return UserConvert.entityToUserDetailResponseDTO(user);
    }

    public Long countUsers() {
        return userMapper.selectCount(new LambdaQueryWrapper<>());
    }
}
