package com.workorder.agent.lc4j.config;

import com.workorder.agent.lc4j.agent.KnowledgeAssistant;
import com.workorder.agent.lc4j.agent.ReportGenerator;
import com.workorder.agent.lc4j.agent.WorkOrderParser;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * LangChain4j LLM 配置 —— 替代手写版 LLMClient（234行 → 1个 ChatLanguageModel + 3个 AiServices Bean）。
 *
 * <p>手写版用 OkHttp + FastJSON2 手写 HTTP 调用、重试、JSON 提取。
 * 框架版 10 行 builder 完成：底层通道（ChatLanguageModel） + 声明式接口（AiServices）。</p>
 *
 * <pre>
 * 框架可替代：
 *   LLMClient (234行 → ChatLanguageModel 10行)                     -96%
 *   IntelligentParserTool 的 LLM 调用 (65行 → WorkOrderParser 30行) -54%
 *   RagKnowledgeTool 的 LLM 生成 (30行 → KnowledgeAssistant 15行)   -50%
 *   ReviewReportTool 的 LLM 调用 (80行 → ReportGenerator 40行)      -50%
 *
 * 框架不替代：
 *   DuplicateCheckTool — 手写 TF-IDF 算法
 *   OrderAssignTool — 规则匹配引擎
 *   TextSimilarityUtils — 数学工具类
 *   AgentAsyncProcessor — 异步编排流水线
 *   所有 Controller/Service/Entity/Mapper
 * </pre>
 */
@Slf4j
@Configuration
public class LLMConfig {

    @Value("${llm.api-url}")
    private String apiUrl;

    @Value("${llm.api-key}")
    private String apiKey;

    @Value("${llm.model:deepseek-chat}")
    private String modelName;

    @Value("${llm.temperature:0.3}")
    private double temperature;

    @Value("${llm.max-tokens:4096}")
    private int maxTokens;

    @Value("${llm.timeout-seconds:120}")
    private long timeoutSeconds;

    @Value("${llm.max-retries:3}")
    private int maxRetries;

    /**
     * ChatLanguageModel —— 底层大模型通道，替代手写版 LLMClient 的 234 行代码。
     *
     * <p>手写版的能力映射：
     * <ul>
     *   <li>手写 OkHttp 连接池 → 框架内置</li>
     *   <li>手写 executeWithRetry (45行) → maxRetries(3)</li>
     *   <li>手写 buildRequestBody 拼接 JSON → 框架内置</li>
     *   <li>手写 extractContent 解析响应 → 框架内置</li>
     *   <li>手写 extractJson 处理 markdown 包裹 → AiServices 自动处理</li>
     * </ul>
     */
    @Bean
    public ChatLanguageModel chatLanguageModel() {
        log.info("初始化 LangChain4j ChatLanguageModel: url={}, model={}", apiUrl, modelName);
        return OpenAiChatModel.builder()
                .baseUrl(apiUrl)
                .apiKey(apiKey)
                .modelName(modelName)
                .temperature(temperature)
                .maxTokens(maxTokens)
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .maxRetries(maxRetries)
                .build();
    }

    /**
     * WorkOrderParser —— AI 意图识别，替代 IntelligentParserTool 中的 LLM 调用。
     *
     * <p>手写版：{@code llmClient.chatForObject(systemPrompt, userMessage, AiParseResult.class)}
     * <br>框架版：{@code workOrderParser.parse(title, content)} 直接返回 AiParseResult</p>
     */
    @Bean
    public WorkOrderParser workOrderParser(ChatLanguageModel model) {
        return AiServices.builder(WorkOrderParser.class)
                .chatLanguageModel(model)
                .build();
    }

    /**
     * KnowledgeAssistant —— RAG 智能答疑，替代 RagKnowledgeTool 中的 LLM 生成调用。
     *
     * <p>检索仍用 TF-IDF 手写，生成用 AiServices 声明式接口。</p>
     */
    @Bean
    public KnowledgeAssistant knowledgeAssistant(ChatLanguageModel model) {
        return AiServices.builder(KnowledgeAssistant.class)
                .chatLanguageModel(model)
                .build();
    }

    /**
     * ReportGenerator —— 周期复盘报告，替代 ReviewReportTool 中的 LLM 调用。
     *
     * <p>数据统计仍手写，报告生成用 AiServices 声明式接口。</p>
     */
    @Bean
    public ReportGenerator reportGenerator(ChatLanguageModel model) {
        return AiServices.builder(ReportGenerator.class)
                .chatLanguageModel(model)
                .build();
    }
}
