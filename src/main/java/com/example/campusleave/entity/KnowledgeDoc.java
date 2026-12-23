package com.example.campusleave.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Builder
@Data
@TableName("knowledge_doc")
public class KnowledgeDoc {
    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("doc_name")
    private String docName;

    @TableField("file_url")
    private String fileUrl;

    @TableField("doc_content")
    private String docContent;

    @TableField("create_time")
    private LocalDateTime createTime;
}
