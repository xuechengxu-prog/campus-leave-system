package com.example.campusleave.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.common.ResultCode;
import com.example.campusleave.dto.command.PasswordResetCodeCommandDTO;
import com.example.campusleave.dto.command.PasswordResetCommandDTO;
import com.example.campusleave.dto.command.SmsCodeCommandDTO;
import com.example.campusleave.dto.command.SmsLoginCommandDTO;
import com.example.campusleave.dto.command.UserLoginCommandDTO;
import com.example.campusleave.dto.command.UserRegisterCommandDTO;
import com.example.campusleave.dto.response.UserDetailResponseDTO;
import com.example.campusleave.dto.response.UserLoginResponseDTO;
import com.example.campusleave.entity.ClassInfo;
import com.example.campusleave.entity.User;
import com.example.campusleave.exception.BusinessException;
import com.example.campusleave.mapper.ClassInfoMapper;
import com.example.campusleave.mapper.UserMapper;
import com.example.campusleave.service.convert.UserConvert;
import com.example.campusleave.util.JwtTokenUtil;
import com.example.campusleave.util.SensitiveDataUtil;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    @Resource
    private UserMapper userMapper;
    @Resource
    private PasswordEncoder passwordEncoder;
    @Resource
    private VerifyCodeService verifyCodeService;
    @Resource
    private NotifyService notifyService;
    @Resource
    private ClassInfoMapper classInfoMapper;

    public UserLoginResponseDTO login(UserLoginCommandDTO loginDTO) {
        LambdaQueryWrapper<User> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(User::getUsername, loginDTO.getUsername())
                .or().eq(User::getEmail, loginDTO.getUsername());
        User user = userMapper.selectOne(queryWrapper);

        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST);
        }
        String inputPassword = loginDTO.getPassword().trim();
        if (!passwordEncoder.matches(inputPassword, user.getPassword())) {
            throw new BusinessException(ResultCode.PASSWORD_WRONG);
        }
        if (!user.isActive()) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }

        String token = JwtTokenUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        return UserConvert.entityToLoginResponseDTO(user, token);
    }

    @Transactional
    public UserDetailResponseDTO register(UserRegisterCommandDTO dto) {
        if (!dto.getPassword().equals(dto.getConfirmPassword())) {
            throw new BusinessException("两次密码不一致");
        }

        LambdaQueryWrapper<User> usernameWrapper = new LambdaQueryWrapper<>();
        usernameWrapper.eq(User::getUsername, dto.getUsername());
        if (userMapper.selectCount(usernameWrapper) > 0) {
            throw new BusinessException(ResultCode.USER_EXIST);
        }

        String phoneHash = SensitiveDataUtil.phoneHash(dto.getPhone());
        LambdaQueryWrapper<User> phoneWrapper = new LambdaQueryWrapper<>();
        phoneWrapper.eq(User::getPhoneHash, phoneHash);
        if (userMapper.selectCount(phoneWrapper) > 0) {
            throw new BusinessException(ResultCode.PHONE_EXIST);
        }

        String encodedPassword = passwordEncoder.encode(dto.getPassword().trim());
        User user = UserConvert.registerCommandToEntity(dto, encodedPassword);
        user.setPhone(SensitiveDataUtil.encrypt(dto.getPhone()));
        user.setPhoneHash(phoneHash);
        ClassInfo defaultClass = classInfoMapper.selectOne(new LambdaQueryWrapper<ClassInfo>()
                .orderByAsc(ClassInfo::getId).last("limit 1"));
        if (defaultClass != null) {
            user.setClassId(defaultClass.getId());
        }
        userMapper.insert(user);
        return UserConvert.entityToUserDetailResponseDTO(user);
    }

    public void sendPasswordResetCode(PasswordResetCodeCommandDTO dto) {
        String email = dto.getEmail().trim();
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST, "该邮箱未绑定账号");
        }
        String code = verifyCodeService.send(VerifyCodeService.SCENE_RESET_PASSWORD, email);
        notifyService.sendResetCode(email, code);
    }

    @Transactional
    public void resetPassword(PasswordResetCommandDTO dto) {
        String email = dto.getEmail().trim();
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getEmail, email));
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST, "该邮箱未绑定账号");
        }
        verifyCodeService.verify(VerifyCodeService.SCENE_RESET_PASSWORD, email, dto.getCode());
        user.setPassword(passwordEncoder.encode(dto.getNewPassword().trim()));
        user.setUpdateTime(java.time.LocalDateTime.now());
        userMapper.updateById(user);
    }

    public void sendLoginCode(SmsCodeCommandDTO dto) {
        String phone = dto.getPhone().trim();
        String hash = SensitiveDataUtil.phoneHash(phone);
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhoneHash, hash));
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST, "该手机号未绑定账号");
        }
        if (!user.isActive()) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        String code = verifyCodeService.send(VerifyCodeService.SCENE_LOGIN, hash);
        notifyService.sendLoginCode(phone, code);
    }

    public UserLoginResponseDTO loginBySms(SmsLoginCommandDTO dto) {
        String hash = SensitiveDataUtil.phoneHash(dto.getPhone().trim());
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getPhoneHash, hash));
        if (user == null) {
            throw new BusinessException(ResultCode.USER_NOT_EXIST, "该手机号未绑定账号");
        }
        if (!user.isActive()) {
            throw new BusinessException(ResultCode.USER_DISABLED);
        }
        verifyCodeService.verify(VerifyCodeService.SCENE_LOGIN, hash, dto.getCode());
        String token = JwtTokenUtil.generateToken(user.getId(), user.getUsername(), user.getRole());
        return UserConvert.entityToLoginResponseDTO(user, token);
    }
}
