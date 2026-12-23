package com.example.campusleave.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("course")
public class Course {
    @TableId(type = IdType.AUTO)
    private Long id;
    @TableField("class_id")
    private Long classId;
    @TableField("course_name")
    private String courseName;
    @TableField("teacher_id")
    private Long teacherId;
    @TableField("teacher_name")
    private String teacherName;
    private Integer weekday;
    @TableField("start_section")
    private Integer startSection;
    @TableField("end_section")
    private Integer endSection;
    @TableField("start_week")
    private Integer startWeek;
    @TableField("end_week")
    private Integer endWeek;
    private String location;
    @TableField("create_time")
    private LocalDateTime createTime;
}
