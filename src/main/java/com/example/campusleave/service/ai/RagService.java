package com.example.campusleave.service.ai;

import com.example.campusleave.service.ai.retrieval.Bm25Index;
import com.example.campusleave.service.ai.retrieval.HybridRetriever;
import com.example.campusleave.service.ai.retrieval.Reranker;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RAG 检索服务（优化版）
 *
 * 优化内容：
 * 1. 混合检索：向量检索 + BM25 关键词检索（RRF融合）
 * 2. 多信号重排序：词项重叠、短语匹配、元数据匹配、关键词密度
 * 3. 优化分块策略：更小的分块 + 更大的重叠 + 丰富元数据
 * 4. 自动分类：根据内容自动标注文档类别标签
 */
@Service
public class RagService {

    private static final Logger log = LoggerFactory.getLogger(RagService.class);

    @Resource
    private EmbeddingModel embeddingModel;

    @Resource
    private InMemoryEmbeddingStore<TextSegment> embeddingStore;

    @Resource
    private Bm25Index bm25Index;

    @Resource
    private HybridRetriever hybridRetriever;

    @Resource
    private Reranker reranker;

    // 分块参数（优化后：更小的块 + 更大的重叠，提升精确率）
    @Value("${rag.chunk-size:300}")
    private int chunkSize;

    @Value("${rag.chunk-overlap:80}")
    private int chunkOverlap;

    // 检索参数
    @Value("${rag.vector-topk:10}")
    private int vectorTopK;

    @Value("${rag.bm25-topk:10}")
    private int bm25TopK;

    @Value("${rag.rerank-topk:5}")
    private int rerankTopK;

    @Value("${rag.min-score:0.5}")
    private double minScore;

    // 是否启用混合检索
    @Value("${rag.hybrid-search:true}")
    private boolean hybridSearchEnabled;

    // 是否启用重排序
    @Value("${rag.rerank-enabled:true}")
    private boolean rerankEnabled;

    private DocumentSplitter splitter;

    // 已索引的片段总数
    private volatile int indexedSegmentCount = 0;

    // 校园场景关键词分类映射（用于自动元数据标注）
    private static final Pattern CATEGORY_PATTERN = Pattern.compile(
            "(请假|休学|复学|退学|事假|病假|紧急|假期)|" +
            "(学生证|校园卡|图书|借书|借阅|宿舍|报修|教室|借用|社团)|" +
            "(违纪|处分|考试|作弊|警告|记过|留校|开除)|" +
            "(奖学金|助学金|学费|减免|补助|贷款)|" +
            "(补办|挂失|办理|申请|流程|手续)|" +
            "(成绩|选课|退课|补考|重修|复查)|" +
            "(转专业|实习|毕业论文|答辩|学位证|毕业)|" +
            "(心理|咨询|辅导)|" +
            "(学籍|注册|报到|入学)"
    );

    @PostConstruct
    public void init() {
        // 优化分块策略：更小的块 + 更大的重叠
        // 小块：提升精确率，减少无关内容混入
        // 大重叠：保证语义完整性，避免边界信息丢失
        splitter = DocumentSplitters.recursive(chunkSize, chunkOverlap);
        log.info("[RAG] 初始化完成: chunkSize={}, chunkOverlap={}, hybridSearch={}, rerank={}",
                chunkSize, chunkOverlap, hybridSearchEnabled, rerankEnabled);
    }

    /**
     * 索引文档
     */
    public void indexDocument(String docName, String content) {
        try {
            Document doc = Document.from(content);
            doc.metadata().put("docName", docName);

            // 自动提取文档类别标签
            String category = detectCategory(content, docName);
            doc.metadata().put("category", category);

            List<TextSegment> segments = splitter.split(doc);
            log.info("[RAG] 文档「{}」分块完成，共 {} 个片段 (类别: {})",
                    docName, segments.size(), category);

            // 为每个片段添加元数据
            for (int i = 0; i < segments.size(); i++) {
                TextSegment segment = segments.get(i);
                segment.metadata().put("docName", docName);
                segment.metadata().put("category", category);
                segment.metadata().put("chunkIndex", String.valueOf(i));
                segment.metadata().put("totalChunks", String.valueOf(segments.size()));
                // 提取片段关键词作为元数据
                String keywords = extractKeywords(segment.text(), 5);
                segment.metadata().put("keywords", keywords);
            }

            // 1. 写入向量索引
            embeddingStore.addAll(embeddingModel.embedAll(segments).content(), segments);

            // 2. 写入 BM25 索引
            bm25Index.addAllSegments(segments);

            indexedSegmentCount += segments.size();
            log.info("[RAG] 文档「{}」索引完成 (向量+BM25)", docName);
        } catch (Exception e) {
            log.error("[RAG] 文档「{}」索引失败: {}", docName, e.getMessage(), e);
        }
    }

    /**
     * 检索相关文档（优化版：混合检索 + 重排序）
     * @param query 查询文本
     * @param maxResults 最大返回数量
     * @return 格式化的检索结果文本
     */
    public String retrieveRelevant(String query, int maxResults) {
        try {
            List<Reranker.RerankResult> results = retrieveWithDetails(query, maxResults);

            if (results.isEmpty()) {
                log.info("[RAG] 查询「{}」未找到相关文档片段", query);
                return null;
            }

            StringBuilder sb = new StringBuilder();
            for (Reranker.RerankResult result : results) {
                TextSegment seg = result.segment();
                var metaMap = seg.metadata().toMap();
                String docName = (String) metaMap.get("docName");
                String category = (String) metaMap.get("category");
                sb.append("--- 文档: ").append(docName != null ? docName : "未知")
                  .append(" | 类别: ").append(category != null ? category : "未分类")
                  .append(" | 相关度: ").append(String.format("%.2f", result.finalScore()))
                  .append(" ---\n")
                  .append(seg.text())
                  .append("\n\n");
            }
            log.info("[RAG] 查询「{}」匹配到 {} 个片段 (hybrid={}, rerank={})",
                    query, results.size(), hybridSearchEnabled, rerankEnabled);
            return sb.toString();
        } catch (Exception e) {
            log.warn("[RAG] 检索失败: {}", e.getMessage());
            return null;
        }
    }

    /**
     * 检索并返回详细结果（供评估使用）
     */
    public List<Reranker.RerankResult> retrieveWithDetails(String query, int maxResults) {
        try {
            int effectiveTopK = Math.min(rerankTopK, maxResults * 2);

            if (hybridSearchEnabled) {
                // 混合检索 + 重排序
                List<HybridRetriever.RetrievalResult> candidates = hybridRetriever.hybridSearch(
                        query, effectiveTopK, vectorTopK, bm25TopK, minScore);

                if (candidates.isEmpty()) {
                    return new ArrayList<>();
                }

                if (rerankEnabled) {
                    return reranker.rerank(query, candidates, maxResults);
                } else {
                    // 不重排序，直接转换格式
                    List<Reranker.RerankResult> results = new ArrayList<>();
                    for (HybridRetriever.RetrievalResult c : candidates) {
                        results.add(new Reranker.RerankResult(
                                c.segment(), c.score(), c.score(), c.vectorScore(), c.source(),
                                0, 0, 0, 0));
                    }
                    if (results.size() > maxResults) {
                        results = results.subList(0, maxResults);
                    }
                    return results;
                }
            } else {
                // 纯向量检索（向后兼容）
                var embedding = embeddingModel.embed(query).content();
                var searchRequest = dev.langchain4j.store.embedding.EmbeddingSearchRequest.builder()
                        .queryEmbedding(embedding)
                        .maxResults(maxResults)
                        .minScore(minScore)
                        .build();
                var matches = embeddingStore.search(searchRequest).matches();

                List<Reranker.RerankResult> results = new ArrayList<>();
                for (var match : matches) {
                    results.add(new Reranker.RerankResult(
                            match.embedded(), match.score(), match.score(), match.score(),
                            HybridRetriever.RetrievalSource.VECTOR, 0, 0, 0, 0));
                }
                return results;
            }
        } catch (Exception e) {
            log.warn("[RAG] 检索失败: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    public int getIndexedSegmentCount() {
        return indexedSegmentCount;
    }

    public void clearAll() {
        embeddingStore.removeAll();
        bm25Index.clear();
        indexedSegmentCount = 0;
        log.info("[RAG] 所有索引已清空（向量+BM25）");
    }

    /**
     * 自动检测文档类别
     */
    private String detectCategory(String content, String docName) {
        String text = (docName + " " + content).toLowerCase();
        Matcher matcher = CATEGORY_PATTERN.matcher(text);

        List<String> categories = new ArrayList<>();
        while (matcher.find()) {
            for (int i = 1; i <= matcher.groupCount(); i++) {
                if (matcher.group(i) != null) {
                    String cat = getCategoryName(i);
                    if (!categories.contains(cat)) {
                        categories.add(cat);
                    }
                }
            }
        }

        if (categories.isEmpty()) {
            return "其他";
        }
        return String.join(",", categories);
    }

    private String getCategoryName(int groupIndex) {
        return switch (groupIndex) {
            case 1 -> "请假休学";
            case 2 -> "校园生活";
            case 3 -> "违纪处分";
            case 4 -> "资助奖励";
            case 5 -> "办事流程";
            case 6 -> "学业课程";
            case 7 -> "毕业实习";
            case 8 -> "心理健康";
            case 9 -> "学籍管理";
            default -> "其他";
        };
    }

    /**
     * 提取文本关键词（简单实现：取高频词）
     */
    private String extractKeywords(String text, int topN) {
        // 简单提取：取中文 bigram 高频词
        java.util.Map<String, Integer> freqMap = new java.util.HashMap<>();
        for (int i = 0; i < text.length() - 1; i++) {
            char c1 = text.charAt(i);
            char c2 = text.charAt(i + 1);
            if (isChineseChar(c1) && isChineseChar(c2)) {
                String bigram = text.substring(i, i + 2);
                freqMap.merge(bigram, 1, Integer::sum);
            }
        }

        List<java.util.Map.Entry<String, Integer>> sorted = new ArrayList<>(freqMap.entrySet());
        sorted.sort((a, b) -> Integer.compare(b.getValue(), a.getValue()));

        List<String> keywords = new ArrayList<>();
        for (int i = 0; i < Math.min(topN, sorted.size()); i++) {
            keywords.add(sorted.get(i).getKey());
        }
        return String.join(",", keywords);
    }

    private boolean isChineseChar(char c) {
        return c >= '\u4e00' && c <= '\u9fff';
    }
}
