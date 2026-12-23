package com.example.campusleave.service.ai.retrieval;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.model.embedding.EmbeddingModel;
import jakarta.annotation.Resource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 混合检索器
 * 结合向量检索（语义相似度）和 BM25 关键词检索（词项匹配）
 * 使用 RRF (Reciprocal Rank Fusion) 算法融合两路结果
 */
@Component
public class HybridRetriever {

    private static final Logger log = LoggerFactory.getLogger(HybridRetriever.class);

    // RRF 融合参数
    private static final int RRF_K = 60;

    // 向量检索权重
    private static final double VECTOR_WEIGHT = 0.6;

    // BM25 检索权重
    private static final double BM25_WEIGHT = 0.4;

    @Resource
    private EmbeddingStore<TextSegment> embeddingStore;

    @Resource
    private EmbeddingModel embeddingModel;

    @Resource
    private Bm25Index bm25Index;

    /**
     * 混合检索
     * @param query 查询文本
     * @param topK 最终返回数量
     * @param vectorTopK 向量检索候选数（应大于 topK）
     * @param bm25TopK BM25 检索候选数（应大于 topK）
     * @param minScore 向量检索最低相似度阈值
     * @return 融合排序后的检索结果
     */
    public List<RetrievalResult> hybridSearch(String query, int topK,
                                               int vectorTopK, int bm25TopK,
                                               double minScore) {
        // 1. 向量检索
        List<EmbeddingMatch<TextSegment>> vectorResults = vectorSearch(query, vectorTopK, minScore);

        // 2. BM25 检索
        List<Bm25Index.Bm25Result> bm25Results = bm25Index.search(query, bm25TopK);

        // 3. 构建片段到分数的映射
        Map<Integer, Double> vectorScores = new HashMap<>();
        Map<Integer, Double> bm25Scores = new HashMap<>();
        Map<Integer, TextSegment> segmentMap = new HashMap<>();
        Map<Integer, Double> vectorRawScores = new HashMap<>();

        // 收集向量检索结果
        for (int i = 0; i < vectorResults.size(); i++) {
            EmbeddingMatch<TextSegment> match = vectorResults.get(i);
            // 通过文本内容+docName 找对应索引（需要与 BM25 对应）
            // 由于我们使用同一批 segments，用文本内容做匹配
            TextSegment seg = match.embedded();
            int idx = findSegmentIndex(seg, segmentMap);
            if (idx < 0) {
                idx = segmentMap.size();
                segmentMap.put(idx, seg);
            }
            vectorScores.put(idx, 1.0 / (RRF_K + i + 1));
            vectorRawScores.put(idx, match.score());
        }

        // 收集 BM25 结果
        for (int i = 0; i < bm25Results.size(); i++) {
            Bm25Index.Bm25Result result = bm25Results.get(i);
            TextSegment seg = bm25Index.getSegment(result.segmentIndex());
            if (seg == null) continue;

            int idx = findSegmentIndex(seg, segmentMap);
            if (idx < 0) {
                idx = segmentMap.size();
                segmentMap.put(idx, seg);
            }
            // 归一化 BM25 分数
            bm25Scores.put(idx, 1.0 / (RRF_K + i + 1));
        }

        // 4. RRF 融合
        List<RetrievalResult> fusedResults = new ArrayList<>();
        for (Map.Entry<Integer, TextSegment> entry : segmentMap.entrySet()) {
            int idx = entry.getKey();
            TextSegment segment = entry.getValue();

            double vectorScore = vectorScores.getOrDefault(idx, 0.0);
            double bm25Score = bm25Scores.getOrDefault(idx, 0.0);

            // 加权 RRF 融合
            double fusedScore = VECTOR_WEIGHT * vectorScore + BM25_WEIGHT * bm25Score;

            // 如果只有单一路结果，降低分数权重
            boolean hasBoth = vectorScores.containsKey(idx) && bm25Scores.containsKey(idx);

            fusedResults.add(new RetrievalResult(
                    segment,
                    fusedScore,
                    vectorRawScores.getOrDefault(idx, 0.0),
                    hasBoth ? RetrievalSource.BOTH :
                            (vectorScores.containsKey(idx) ? RetrievalSource.VECTOR : RetrievalSource.BM25)
            ));
        }

        // 5. 按融合分数排序
        fusedResults.sort((a, b) -> Double.compare(b.score(), a.score()));

        // 6. 取 topK
        if (fusedResults.size() > topK) {
            fusedResults = fusedResults.subList(0, topK);
        }

        log.debug("[HybridRetriever] 查询「{}」向量命中{}个, BM25命中{}个, 融合后返回{}个",
                query, vectorResults.size(), bm25Results.size(), fusedResults.size());

        return fusedResults;
    }

    /**
     * 纯向量检索
     */
    public List<EmbeddingMatch<TextSegment>> vectorSearch(String query, int topK, double minScore) {
        try {
            var embedding = embeddingModel.embed(query).content();
            var searchRequest = EmbeddingSearchRequest.builder()
                    .queryEmbedding(embedding)
                    .maxResults(topK)
                    .minScore(minScore)
                    .build();
            return embeddingStore.search(searchRequest).matches();
        } catch (Exception e) {
            log.warn("[HybridRetriever] 向量检索失败: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    /**
     * 在 segmentMap 中查找已有片段的索引
     */
    private int findSegmentIndex(TextSegment segment, Map<Integer, TextSegment> segmentMap) {
        String text = segment.text();
        var metaMap = segment.metadata().toMap();
        String docName = (String) metaMap.get("docName");
        for (Map.Entry<Integer, TextSegment> entry : segmentMap.entrySet()) {
            TextSegment existing = entry.getValue();
            if (text.equals(existing.text())) {
                var existingMetaMap = existing.metadata().toMap();
                String existingDocName = (String) existingMetaMap.get("docName");
                if (Objects.equals(docName, existingDocName)) {
                    return entry.getKey();
                }
            }
        }
        return -1;
    }

    /**
     * 检索结果来源
     */
    public enum RetrievalSource {
        VECTOR, BM25, BOTH
    }

    /**
     * 检索结果
     */
    public record RetrievalResult(
            TextSegment segment,
            double score,          // 融合分数
            double vectorScore,    // 原始向量分数
            RetrievalSource source // 来源
    ) {}
}
