package com.workorder.agent.lc4j.tool;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.workorder.agent.lc4j.agent.KnowledgeAssistant;
import com.workorder.agent.lc4j.entity.WorkKnowledge;
import com.workorder.agent.lc4j.mapper.WorkKnowledgeMapper;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 轻量化 RAG 知识库工具 —— LangChain4j 重写版。
 *
 * <p>核心变化：LLM 生成从 {@code llmClient.chat()} 替换为 {@code knowledgeAssistant.answer()}。
 *
 * <pre>
 * 设计意图：检索（TF-IDF 相似度计算）保留手写——这是算法逻辑，不是 LLM 框架的事。
 *          生成（基于检索结果写答复）交给 AiServices。
 * </pre>
 *
 * <p>技术上：
 * <ul>
 *   <li>不用向量数据库——数据量小（几百条 FAQ），TF-IDF 够用</li>
 *   <li>全量内存加载——速度快，适合小规模</li>
 *   <li>{@code synchronized} 保证索引重建的线程安全</li>
 *   <li>无匹配时返回 null → 上层降级转人工</li>
 * </ul>
 */
@Slf4j
@Component
public class RagKnowledgeTool {

    private final WorkKnowledgeMapper knowledgeMapper;
    private final KnowledgeAssistant knowledgeAssistant;
    private final int topK;
    private final double similarityThreshold;

    /** 全量知识库缓存 */
    private List<KnowledgeDoc> docs = new ArrayList<>();

    /** 全局 IDF */
    private Map<String, Double> idf = new HashMap<>();

    public RagKnowledgeTool(WorkKnowledgeMapper knowledgeMapper,
                            KnowledgeAssistant knowledgeAssistant,
                            @Value("${agent.rag.top-k:5}") int topK,
                            @Value("${agent.rag.similarity-threshold:0.3}") double similarityThreshold) {
        this.knowledgeMapper = knowledgeMapper;
        this.knowledgeAssistant = knowledgeAssistant;
        this.topK = topK;
        this.similarityThreshold = similarityThreshold;
    }

    @PostConstruct
    public void init() {
        refreshIndex();
    }

    /**
     * 刷新知识库索引。
     */
    public synchronized void refreshIndex() {
        List<WorkKnowledge> list = knowledgeMapper.selectList(
                new LambdaQueryWrapper<WorkKnowledge>()
                        .eq(WorkKnowledge::getStatus, 1)
        );
        docs = list.stream().map(k -> {
            KnowledgeDoc doc = new KnowledgeDoc();
            doc.setId(k.getId());
            doc.setTitle(k.getTitle());
            doc.setContent(k.getContent());
            doc.setModule(k.getModule());
            String fullText = k.getTitle() + " " + k.getContent();
            if (StrUtil.isNotBlank(k.getKeywords())) {
                fullText += " " + k.getKeywords();
            }
            doc.setTokens(TextSimilarityUtils.tokenize(fullText));
            doc.setTf(TextSimilarityUtils.computeTF(doc.getTokens()));
            return doc;
        }).collect(Collectors.toList());

        // 计算全局 IDF
        List<List<String>> allTokenLists = docs.stream()
                .map(KnowledgeDoc::getTokens)
                .collect(Collectors.toList());
        idf = TextSimilarityUtils.computeIDF(allTokenLists);
        log.info("RAG 知识库索引刷新完成，共 {} 篇文档", docs.size());
    }

    /**
     * 根据问题检索最匹配的知识点（TF-IDF 手写，不受框架影响）。
     */
    public List<KnowledgeDoc> search(String query) {
        if (CollUtil.isEmpty(docs)) {
            return Collections.emptyList();
        }

        List<String> queryTokens = TextSimilarityUtils.tokenize(query);
        Map<String, Double> queryTF = TextSimilarityUtils.computeTF(queryTokens);
        double[] queryVec = TextSimilarityUtils.buildVector(queryTF, idf);

        List<DocSimilarity> similarities = new ArrayList<>();
        for (KnowledgeDoc doc : docs) {
            double[] docVec = TextSimilarityUtils.buildVector(doc.getTf(), idf);
            double sim = TextSimilarityUtils.cosineSimilarity(queryVec, docVec);
            if (sim >= similarityThreshold) {
                DocSimilarity ds = new DocSimilarity();
                ds.setDoc(doc);
                ds.setSimilarity(sim);
                similarities.add(ds);
            }
        }

        similarities.sort((a, b) -> Double.compare(b.getSimilarity(), a.getSimilarity()));

        return similarities.stream()
                .limit(topK)
                .map(DocSimilarity::getDoc)
                .collect(Collectors.toList());
    }

    /**
     * RAG 智能答疑：手写 TF-IDF 检索 + AiServices LLM 生成答复。
     *
     * <p>手写版：{@code llmClient.chat(systemPrompt, context + question)}
     * <br>框架版：{@code knowledgeAssistant.answer(context, question)}</p>
     */
    public String answer(String question) {
        List<KnowledgeDoc> matched = search(question);

        if (CollUtil.isEmpty(matched)) {
            log.info("RAG 未匹配到相关知识点，问题: {}", question);
            return null;
        }

        StringBuilder context = new StringBuilder();
        for (int i = 0; i < matched.size(); i++) {
            KnowledgeDoc doc = matched.get(i);
            context.append("【知识点").append(i + 1).append("】").append(doc.getTitle()).append("\n");
            context.append(doc.getContent()).append("\n\n");
        }

        // 框架版：一行调用替代手写版 7 行 systemPrompt + llmClient.chat()
        return knowledgeAssistant.answer(context.toString(), question);
    }

    // ==================== 内部类 ====================

    @Data
    public static class KnowledgeDoc {
        private Long id;
        private String title;
        private String content;
        private String module;
        private List<String> tokens;
        private Map<String, Double> tf;
    }

    @Data
    private static class DocSimilarity {
        private KnowledgeDoc doc;
        private double similarity;
    }
}
