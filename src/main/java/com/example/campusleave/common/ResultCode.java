package com.example.campusleave.common;

import lombok.Getter;

@Getter
public enum ResultCode {
    SUCCESS("200", "操作成功"),
    ERROR("-1", "操作失败"),

    PARAM_ERROR("400", "请求参数错误"),
    FORBIDDEN("403", "权限不足，禁止访问"),
    NOT_FOUND("404", "资源不存在"),
    CONFLICT("409", "业务冲突"),
    SERVER_ERROR("500", "服务器内部异常"),

    UNAUTHORIZED("401", "未登录或Token已失效"),
    TOKEN_EMPTY("401", "Token不能为空"),
    TOKEN_EXPIRED("401", "Token已过期，请重新登录"),
    TOKEN_SIGNATURE_ERROR("401", "Token非法或被篡改"),
    TOKEN_PARSE_ERROR("401", "Token解析失败"),
    TOKEN_INVALID("401", "该Token无效，请重新登录"),
    TOKEN_ACCESS_FORBIDDEN("401", "Token已被禁止访问请联系管理员"),

    FILE_UPLOAD_FAIL("5001", "文件上传失败"),
    USER_EXIST("6001", "账号已存在"),
    USER_NOT_EXIST("6002", "用户不存在"),
    PASSWORD_WRONG("6003", "密码错误"),
    USER_DISABLED("6004", "账号已被管理员禁用"),
    PHONE_EXIST("6005", "手机号已存在"),
    LEAVE_NOT_EXIST("7001", "请假记录不存在"),
    LEAVE_STATUS_NOT_ALLOWED("7002", "当前请假状态不允许此操作"),
    LEAVE_TIME_INVALID("7003", "请假结束时间必须晚于开始时间");

    private final String code;
    private final String msg;

    ResultCode(String code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
