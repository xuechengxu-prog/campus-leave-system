package com.example.campusleave.service.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.entity.KnowledgeDoc;
import com.example.campusleave.mapper.KnowledgeDocMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class KnowledgeService {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeService.class);

    @Resource
    private KnowledgeDocMapper knowledgeDocMapper;
    @Resource
    private RagService ragService;

    @Value("${file.upload-dir:./uploads}")
    private String uploadDir;

    @PostConstruct
    public void rebuildIndexOnStartup() {
        try {
            List<KnowledgeDoc> docs = knowledgeDocMapper.selectList(null);
            if (docs.isEmpty()) {
                log.info("[KnowledgeService] 数据库无文档，跳过索引重建");
                return;
            }
            ragService.clearAll();
            for (KnowledgeDoc doc : docs) {
                if (doc.getDocContent() != null && !doc.getDocContent().isBlank()) {
                    ragService.indexDocument(doc.getDocName(), doc.getDocContent());
                }
            }
            log.info("[KnowledgeService] 启动时重建索引完成，共 {} 篇文档，{} 个片段",
                    docs.size(), ragService.getIndexedSegmentCount());
        } catch (Exception e) {
            log.warn("[KnowledgeService] 启动索引重建失败: {}", e.getMessage());
        }
    }

    public KnowledgeDoc uploadDoc(MultipartFile file) throws IOException {
        String originalName = file.getOriginalFilename();
        String suffix = originalName != null && originalName.contains(".")
                ? originalName.substring(originalName.lastIndexOf("."))
                : "";
        String storedName = UUID.randomUUID() + suffix;
        Path dirPath = Paths.get(uploadDir).toAbsolutePath().normalize().resolve("knowledge");
        if (!Files.exists(dirPath)) {
            Files.createDirectories(dirPath);
        }
        Path filePath = dirPath.resolve(storedName);
        file.transferTo(filePath.toFile());

        String content = extractContent(filePath, originalName, file.getContentType());

        KnowledgeDoc doc = KnowledgeDoc.builder()
                .docName(originalName)
                .fileUrl("/uploads/knowledge/" + storedName)
                .docContent(content)
                .createTime(LocalDateTime.now())
                .build();
        knowledgeDocMapper.insert(doc);
        log.info("知识库文档上传成功: {}", originalName);

        ragService.indexDocument(originalName, content);
        log.info("知识库文档 RAG 索引完成: {}", originalName);

        return doc;
    }

    private String extractContent(Path filePath, String fileName, String contentType) {
        String name = fileName != null ? fileName.toLowerCase() : "";
        if (name.endsWith(".txt") || name.endsWith(".md")
                || (contentType != null && contentType.startsWith("text/"))) {
            try {
                return Files.readString(filePath, StandardCharsets.UTF_8);
            } catch (IOException e) {
                log.warn("文本文件读取失败: {}", fileName, e);
            }
        }
        return "文档：" + fileName + "（二进制格式，内容已存档，AI Agent 将基于文件名和申请上下文进行分析）";
    }

    public List<KnowledgeDoc> listAll() {
        return knowledgeDocMapper.selectList(
                new LambdaQueryWrapper<KnowledgeDoc>()
                        .orderByDesc(KnowledgeDoc::getCreateTime));
    }

    public void deleteById(Long id) {
        knowledgeDocMapper.deleteById(id);
        ragService.clearAll();
        for (KnowledgeDoc doc : knowledgeDocMapper.selectList(null)) {
            if (doc.getDocContent() != null && !doc.getDocContent().isBlank()) {
                ragService.indexDocument(doc.getDocName(), doc.getDocContent());
            }
        }
        log.info("文档删除后已重建索引");
    }
}
