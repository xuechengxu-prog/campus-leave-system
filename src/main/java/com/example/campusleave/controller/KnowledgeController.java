package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.entity.KnowledgeDoc;
import com.example.campusleave.service.ai.KnowledgeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Tag(name = "Knowledge", description = "知识库管理接口")
@RestController
@RequestMapping("/api/v1/admin/knowledge")
@PreAuthorize("hasAuthority('admin')")
public class KnowledgeController {

    @Resource
    private KnowledgeService knowledgeService;

    @Operation(summary = "上传知识库文档")
    @PostMapping("upload")
    public Result<KnowledgeDoc> upload(@RequestParam("file") MultipartFile file) throws IOException {
        return Result.ok(knowledgeService.uploadDoc(file));
    }

    @Operation(summary = "知识库文档列表")
    @GetMapping("list")
    public Result<List<KnowledgeDoc>> list() {
        return Result.ok(knowledgeService.listAll());
    }

    @Operation(summary = "删除知识库文档")
    @DeleteMapping("{docId}")
    public Result<Void> delete(@PathVariable Long docId) {
        knowledgeService.deleteById(docId);
        return Result.ok();
    }
}
