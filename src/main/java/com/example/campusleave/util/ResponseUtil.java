package com.example.campusleave.util;

import cn.hutool.json.JSONUtil;
import com.example.campusleave.common.Result;
import com.example.campusleave.common.ResultCode;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.PrintWriter;

@Component
public class ResponseUtil {

    public static void writeError(HttpServletResponse response, ResultCode resultCode) {
        int statusCode = switch (resultCode) {
            case TOKEN_EMPTY, TOKEN_EXPIRED, TOKEN_SIGNATURE_ERROR, TOKEN_PARSE_ERROR, UNAUTHORIZED ->
                    HttpStatus.UNAUTHORIZED.value();
            case FORBIDDEN, TOKEN_ACCESS_FORBIDDEN -> HttpStatus.FORBIDDEN.value();
            default -> HttpStatus.BAD_REQUEST.value();
        };
        response.setStatus(statusCode);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        try (PrintWriter writer = response.getWriter()) {
            String json = JSONUtil.toJsonStr(Result.error(resultCode.getCode(), resultCode.getMsg(), null));
            writer.print(json);
            writer.flush();
        } catch (IOException e) {
            System.out.println("写入响应失败" + e.getMessage());
        }
    }
}
