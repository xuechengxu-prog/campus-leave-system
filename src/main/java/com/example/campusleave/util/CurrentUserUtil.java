package com.example.campusleave.util;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.example.campusleave.common.ResultCode;
import com.example.campusleave.exception.BusinessException;

public class CurrentUserUtil {

    private CurrentUserUtil() {
    }

    public static Long getUserId() {
        String token = JwtTokenUtil.getCurrentToken();
        DecodedJWT jwt = JwtTokenUtil.verifyToken(token);
        Long userId = jwt.getClaim("id").asLong();
        if (userId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return userId;
    }
}
