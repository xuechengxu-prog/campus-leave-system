package com.example.campusleave.enumclass;

import lombok.Getter;

@Getter
public enum UserStatus {

    NORMAL(1, "正常"),
    DISABLE(0, "禁用");

    private final Integer code;
    private final String description;

    UserStatus(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
}
