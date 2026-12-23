package com.example.campusleave.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.example.campusleave.enumclass.UserStatus;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Builder
@Data
@TableName("sys_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    private String password;

    private String email;

    private String phone;

    @TableField("phone_hash")
    private String phoneHash;

    private Integer status;

    @TableField("real_name")
    private String realName;

    private String role;

    @TableField("class_id")
    private Long classId;

    private String gender;

    @TableField("create_time")
    private LocalDateTime createTime;

    @TableField("update_time")
    private LocalDateTime updateTime;

    public boolean isActive() {
        return UserStatus.NORMAL.getCode().equals(this.status);
    }
}
