package com.example.campusleave.service.ai.tools;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.campusleave.entity.KnowledgeDoc;
import com.example.campusleave.mapper.KnowledgeDocMapper;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class RegulationTool {

    private static final Logger log = LoggerFactory.getLogger(RegulationTool.class);

    @Resource
    private KnowledgeDocMapper knowledgeDocMapper;

    @Tool("搜索校园规章制度数据库，根据关键词查询相关的请假管理办法与校规条款。返回匹配的规章制度文本内容。")
    public String searchRegulation(String keyword) {
        log.info("[Tool] searchRegulation 被调用, keyword={}", keyword);
        try {
            List<KnowledgeDoc> docs = knowledgeDocMapper.selectList(
                    new LambdaQueryWrapper<KnowledgeDoc>()
                            .like(KnowledgeDoc::getDocName, keyword)
                            .or()
                            .like(KnowledgeDoc::getDocContent, keyword)
                            .last("LIMIT 3"));

            if (docs.isEmpty()) {
                return "未找到与「" + keyword + "」相关的校规条款。";
            }

            StringBuilder sb = new StringBuilder();
            for (KnowledgeDoc doc : docs) {
                sb.append("--- ").append(doc.getDocName()).append(" ---\n");
                String content = doc.getDocContent();
                if (content != null && content.length() > 1500) {
                    content = content.substring(0, 1500) + "...(截断)";
                }
                sb.append(content).append("\n\n");
            }
            return sb.toString();
        } catch (Exception e) {
            log.warn("[Tool] searchRegulation 查询失败: {}", e.getMessage());
            return "规章制度查询失败：" + e.getMessage();
        }
    }
}
