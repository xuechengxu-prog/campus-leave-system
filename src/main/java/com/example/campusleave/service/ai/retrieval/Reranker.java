package com.example.campusleave.service.ai.retrieval;

import dev.langchain4j.data.segment.TextSegment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * 多信号重排序器 (Reranker)
 *
 * 融合多路信号对初筛结果进行精排，提升精确率：
 * 1. 查询词项重叠率 (Query Term Overlap)
 * 2. 精确短语匹配 (Exact Phrase Match)
 * 3. 元数据匹配 (文档名称匹配加权)
 * 4. 关键词密度 (Keyword Density)
 * 5. 原始检索分数 (Base Score)
 * 6. 片段位置偏置 (文档前部片段加权)
 */
@Component
public class Reranker {

    private static final Logger log = LoggerFactory.getLogger(Reranker.class);

    // 各信号权重（可根据实际效果调整）
    private static final double W_BASE_SCORE = 0.35;      // 原始检索分数权重
    private static final double W_TERM_OVERLAP = 0.25;    // 词项重叠权重
    private static final double W_PHRASE_MATCH = 0.15;    // 短语匹配权重
    private static final double W_METADATA = 0.15;        // 元数据匹配权重
    private static final double W_KEYWORD_DENSITY = 0.10; // 关键词密度权重

    /**
     * 对检索结果进行重排序
     * @param query 查询文本
     * @param candidates 候选结果列表
     * @param topK 返回前K个
     * @return 重排序后的结果
     */
    public List<RerankResult> rerank(String query, List<HybridRetriever.RetrievalResult> candidates, int topK) {
        if (candidates == null || candidates.isEmpty()) {
            return Collections.emptyList();
        }

        // 提取查询词项
        Set<String> queryTerms = extractTerms(query);
        List<String> queryPhrases = extractPhrases(query);

        // 归一化原始分数 (min-max 归一化)
        double maxBaseScore = candidates.stream()
                .mapToDouble(HybridRetriever.RetrievalResult::score)
                .max().orElse(1.0);
        double minBaseScore = candidates.stream()
                .mapToDouble(HybridRetriever.RetrievalResult::score)
                .min().orElse(0.0);
        double baseScoreRange = maxBaseScore - minBaseScore;
        if (baseScoreRange < 0.0001) baseScoreRange = 1.0;

        // 计算每个候选的重排序分数
        List<RerankResult> results = new ArrayList<>();
        for (HybridRetriever.RetrievalResult candidate : candidates) {
            TextSegment segment = candidate.segment();
            String text = segment.text().toLowerCase();
            var metaMap = segment.metadata().toMap();
            String docName = (String) metaMap.get("docName");
            if (docName == null) docName = "";

            // 信号1: 归一化的原始检索分数
            double normBaseScore = (candidate.score() - minBaseScore) / baseScoreRange;

            // 信号2: 查询词项重叠率
            double termOverlap = computeTermOverlap(queryTerms, text);

            // 信号3: 精确短语匹配
            double phraseMatch = computePhraseMatch(queryPhrases, text);

            // 信号4: 元数据匹配（文档名）
            double metadataMatch = computeMetadataMatch(queryTerms, docName.toLowerCase());

            // 信号5: 关键词密度
            double keywordDensity = computeKeywordDensity(queryTerms, text);

            // 加权融合
            double finalScore =
                    W_BASE_SCORE * normBaseScore +
                    W_TERM_OVERLAP * termOverlap +
                    W_PHRASE_MATCH * phraseMatch +
                    W_METADATA * metadataMatch +
                    W_KEYWORD_DENSITY * keywordDensity;

            results.add(new RerankResult(
                    segment,
                    finalScore,
                    candidate.score(),
                    candidate.vectorScore(),
                    candidate.source(),
                    termOverlap,
                    phraseMatch,
                    metadataMatch,
                    keywordDensity
            ));
        }

        // 按最终分数排序
        results.sort((a, b) -> Double.compare(b.finalScore(), a.finalScore()));

        // 取 topK
        if (results.size() > topK) {
            results = results.subList(0, topK);
        }

        log.debug("[Reranker] 重排序完成，候选数{}，返回前{}个", candidates.size(), results.size());

        return results;
    }

    /**
     * 提取查询词项（中文单字+英文单词，去重）
     */
    private Set<String> extractTerms(String query) {
        Set<String> terms = new HashSet<>();
        if (query == null || query.isEmpty()) {
            return terms;
        }

        String normalized = query.toLowerCase().trim();
        StringBuilder englishWord = new StringBuilder();

        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (Character.isLetterOrDigit(c) && c < 128) {
                englishWord.append(c);
            } else {
                if (englishWord.length() > 0) {
                    terms.add(englishWord.toString());
                    englishWord.setLength(0);
                }
                if (isChineseChar(c)) {
                    terms.add(String.valueOf(c));
                    if (i > 0 && isChineseChar(normalized.charAt(i - 1))) {
                        terms.add(normalized.substring(i - 1, i + 1));
                    }
                }
            }
        }
        if (englishWord.length() > 0) {
            terms.add(englishWord.toString());
        }

        return terms;
    }

    /**
     * 提取查询短语（连续中文词组、英文词组）
     */
    private List<String> extractPhrases(String query) {
        List<String> phrases = new ArrayList<>();
        if (query == null || query.isEmpty()) {
            return phrases;
        }

        String normalized = query.toLowerCase().trim();
        StringBuilder phrase = new StringBuilder();

        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (isChineseChar(c) || (Character.isLetterOrDigit(c) && c < 128)) {
                phrase.append(c);
            } else {
                if (phrase.length() >= 2) {
                    phrases.add(phrase.toString());
                }
                phrase.setLength(0);
            }
        }
        if (phrase.length() >= 2) {
            phrases.add(phrase.toString());
        }

        // 也把整个查询作为短语
        if (!phrases.contains(normalized) && normalized.length() >= 2) {
            phrases.add(0, normalized);
        }

        return phrases;
    }

    /**
     * 计算词项重叠率
     */
    private double computeTermOverlap(Set<String> queryTerms, String text) {
        if (queryTerms.isEmpty()) return 0.0;

        int hitCount = 0;
        for (String term : queryTerms) {
            if (text.contains(term)) {
                hitCount++;
            }
        }
        return (double) hitCount / queryTerms.size();
    }

    /**
     * 计算短语匹配度
     */
    private double computePhraseMatch(List<String> phrases, String text) {
        if (phrases.isEmpty()) return 0.0;

        double totalScore = 0.0;
        for (String phrase : phrases) {
            if (text.contains(phrase)) {
                // 越长的短语匹配，分数越高
                totalScore += Math.min(phrase.length() / 10.0, 1.0);
            }
        }
        return Math.min(totalScore / phrases.size(), 1.0);
    }

    /**
     * 计算元数据匹配度
     */
    private double computeMetadataMatch(Set<String> queryTerms, String metadata) {
        if (queryTerms.isEmpty() || metadata == null || metadata.isEmpty()) {
            return 0.0;
        }

        int hitCount = 0;
        for (String term : queryTerms) {
            if (metadata.contains(term)) {
                hitCount += 2; // 元数据匹配加权
            }
        }
        return Math.min((double) hitCount / queryTerms.size() / 2.0, 1.0);
    }

    /**
     * 计算关键词密度
     */
    private double computeKeywordDensity(Set<String> queryTerms, String text) {
        if (queryTerms.isEmpty() || text == null || text.isEmpty()) {
            return 0.0;
        }

        int totalHits = 0;
        int textLen = text.length();
        if (textLen == 0) return 0.0;

        for (String term : queryTerms) {
            int count = 0;
            int idx = 0;
            while ((idx = text.indexOf(term, idx)) != -1) {
                count++;
                idx += term.length();
            }
            totalHits += count;
        }

        // 归一化：假设密度 5% 为满分
        double density = (double) totalHits / textLen;
        return Math.min(density * 20.0, 1.0);
    }

    private boolean isChineseChar(char c) {
        return c >= '\u4e00' && c <= '\u9fff';
    }

    /**
     * 重排序结果
     */
    public record RerankResult(
            TextSegment segment,
            double finalScore,        // 最终重排序分数
            double baseScore,         // 原始检索分数
            double vectorScore,       // 向量相似度分数
            HybridRetriever.RetrievalSource source, // 来源
            double termOverlap,       // 词项重叠率
            double phraseMatch,       // 短语匹配度
            double metadataMatch,     // 元数据匹配度
            double keywordDensity     // 关键词密度
    ) {}
}
