package com.example.campusleave.service.ai.retrieval;

import dev.langchain4j.data.segment.TextSegment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * BM25 关键词检索索引
 * 针对中文优化：采用字符二元组(bigram)分词，兼顾准确率和效率
 * 支持中英文混合文本
 */
@Component
public class Bm25Index {

    private static final Logger log = LoggerFactory.getLogger(Bm25Index.class);

    // BM25 参数
    private static final double K1 = 1.5;
    private static final double B = 0.75;

    // 文档片段列表
    private final List<TextSegment> segments = new ArrayList<>();

    // 倒排索引: term -> list of (segmentIndex, termFrequency)
    private final Map<String, List<int[]>> invertedIndex = new ConcurrentHashMap<>();

    // 每个文档的长度
    private final List<Integer> docLengths = new ArrayList<>();

    // 平均文档长度
    private double avgDocLength = 0.0;

    // 总文档数
    private int totalDocs = 0;

    /**
     * 添加文档片段到索引
     */
    public synchronized void addSegment(TextSegment segment) {
        int docIndex = segments.size();
        segments.add(segment);

        String text = segment.text();
        Map<String, Integer> termFreq = tokenizeAndCount(text);

        int docLen = 0;
        for (Map.Entry<String, Integer> entry : termFreq.entrySet()) {
            String term = entry.getKey();
            int freq = entry.getValue();
            docLen += freq;

            invertedIndex.computeIfAbsent(term, k -> new ArrayList<>())
                    .add(new int[]{docIndex, freq});
        }

        docLengths.add(docLen);
        totalDocs++;

        // 更新平均文档长度
        avgDocLength = docLengths.stream().mapToInt(Integer::intValue).average().orElse(0.0);
    }

    /**
     * 批量添加文档片段
     */
    public synchronized void addAllSegments(List<TextSegment> segmentList) {
        for (TextSegment segment : segmentList) {
            addSegment(segment);
        }
        log.info("[BM25] 索引构建完成，共 {} 个文档片段，{} 个索引词项",
                totalDocs, invertedIndex.size());
    }

    /**
     * BM25 检索
     * @param query 查询文本
     * @param topK 返回前K个结果
     * @return 排序后的结果列表 (segmentIndex, score)
     */
    public List<Bm25Result> search(String query, int topK) {
        if (totalDocs == 0 || query == null || query.isBlank()) {
            return Collections.emptyList();
        }
     
        Set<String> queryTerms = tokenize(query);
        if (queryTerms.isEmpty()) {
            return Collections.emptyList();
        }

        // 计算每个文档的 BM25 分数
        Map<Integer, Double> docScores = new HashMap<>();

        for (String term : queryTerms) {
            List<int[]> postings = invertedIndex.get(term);
            if (postings == null || postings.isEmpty()) {
                continue;
            }

            // 包含该词项的文档数
            int df = postings.size();
            // IDF 计算 (BM25 标准公式)
            double idf = Math.log(1 + (totalDocs - df + 0.5) / (df + 0.5));

            for (int[] posting : postings) {
                int docIndex = posting[0];
                int tf = posting[1];
                int docLen = docLengths.get(docIndex);

                // BM25 分数计算
                double numerator = tf * (K1 + 1);
                double denominator = tf + K1 * (1 - B + B * docLen / avgDocLength);
                double score = idf * numerator / denominator;

                docScores.merge(docIndex, score, Double::sum);
            }
        }

        // 排序并返回 topK
        List<Bm25Result> results = new ArrayList<>();
        for (Map.Entry<Integer, Double> entry : docScores.entrySet()) {
            results.add(new Bm25Result(entry.getKey(), entry.getValue()));
        }

        results.sort((a, b) -> Double.compare(b.score(), a.score()));

        if (results.size() > topK) {
            results = results.subList(0, topK);
        }

        return results;
    }

    /**
     * 获取指定索引的文档片段
     */
    public TextSegment getSegment(int index) {
        if (index >= 0 && index < segments.size()) {
            return segments.get(index);
        }
        return null;
    }

    /**
     * 清空索引
     */
    public synchronized void clear() {
        segments.clear();
        invertedIndex.clear();
        docLengths.clear();
        avgDocLength = 0.0;
        totalDocs = 0;
        log.info("[BM25] 索引已清空");
    }

    public int getTotalDocs() {
        return totalDocs;
    }

    public int getTermCount() {
        return invertedIndex.size();
    }

    /**
     * 中文分词：字符二元组 + 英文单词
     */
    private Set<String> tokenize(String text) {
        Set<String> terms = new HashSet<>();
        if (text == null || text.isEmpty()) {
            return terms;
        }

        String normalized = text.toLowerCase().trim();
        StringBuilder englishWord = new StringBuilder();

        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);

            // 英文字母或数字，累积成单词
            if (Character.isLetterOrDigit(c) && c < 128) {
                englishWord.append(c);
            } else {
                // 遇到非英文，先输出累积的英文单词
                if (englishWord.length() > 0) {
                    terms.add(englishWord.toString());
                    englishWord.setLength(0);
                }
                // 中文字符：生成 bigram
                if (isChineseChar(c)) {
                    // unigram
                    terms.add(String.valueOf(c));
                    // bigram
                    if (i > 0 && isChineseChar(normalized.charAt(i - 1))) {
                        terms.add(normalized.substring(i - 1, i + 1));
                    }
                }
            }
        }

        // 处理末尾的英文单词
        if (englishWord.length() > 0) {
            terms.add(englishWord.toString());
        }

        return terms;
    }

    /**
     * 分词并统计词频
     */
    private Map<String, Integer> tokenizeAndCount(String text) {
        Map<String, Integer> freqMap = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return freqMap;
        }

        String normalized = text.toLowerCase().trim();
        StringBuilder englishWord = new StringBuilder();

        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);

            if (Character.isLetterOrDigit(c) && c < 128) {
                englishWord.append(c);
            } else {
                if (englishWord.length() > 0) {
                    freqMap.merge(englishWord.toString(), 1, Integer::sum);
                    englishWord.setLength(0);
                }
                if (isChineseChar(c)) {
                    // unigram
                    freqMap.merge(String.valueOf(c), 1, Integer::sum);
                    // bigram
                    if (i > 0 && isChineseChar(normalized.charAt(i - 1))) {
                        freqMap.merge(normalized.substring(i - 1, i + 1), 1, Integer::sum);
                    }
                }
            }
        }

        if (englishWord.length() > 0) {
            freqMap.merge(englishWord.toString(), 1, Integer::sum);
        }

        return freqMap;
    }

    private boolean isChineseChar(char c) {
        return c >= '\u4e00' && c <= '\u9fff';
    }

    /**
     * BM25 检索结果
     */
    public record Bm25Result(int segmentIndex, double score) {}
}
