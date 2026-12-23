package com.example.campusleave.controller;

import com.example.campusleave.common.Result;
import com.example.campusleave.common.ResultCode;
import com.example.campusleave.exception.BusinessException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.UUID;

@Tag(name = "File", description = "文件上传接口")
@RestController
@RequestMapping("/api/v1/file")
public class FileController {

    @Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    @Operation(summary = "请假证明材料上传")
    @PostMapping("upload")
    public Result<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_FAIL);
        }
        String originalName = file.getOriginalFilename();
        String suffix = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf("."))
                : "";
        String storedName = UUID.randomUUID() + suffix;
        try {
            Path dirPath = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("leave");
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }
            Path filePath = dirPath.resolve(storedName);
            file.transferTo(filePath.toFile());
        } catch (IOException e) {
            throw new BusinessException(ResultCode.FILE_UPLOAD_FAIL);
        }
        return Result.ok(Map.of(
                "fileId", storedName,
                "fileName", originalName == null ? storedName : originalName,
                "fileUrl", "/uploads/leave/" + storedName
        ));
    }
}
