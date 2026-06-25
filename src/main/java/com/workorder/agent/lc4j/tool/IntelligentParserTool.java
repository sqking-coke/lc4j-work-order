package com.workorder.agent.lc4j.tool;

import com.workorder.agent.lc4j.agent.WorkOrderParser;
import com.workorder.agent.lc4j.dto.AiParseResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;

/**
 * 工单智能解析工具 —— LangChain4j 重写版。
 *
 * <p>核心变化：LLM 调用从 {@code llmClient.chatForObject()} 替换为 {@code workOrderParser.parse()}。
 *
 * <pre>
 * 手写版：llmClient.chatForObject(PARSE_SYSTEM_PROMPT, userMessage, AiParseResult.class)
 *         需要手动 extractJson() 处理 markdown 包裹 + FastJSON2 反序列化
 * 框架版：workOrderParser.parse(title, content)
 *         AiServices 自动处理 JSON 模式 + 反序列化，返回类型安全
 * </pre>
 *
 * <p>兜底策略保留：LLM 异常时返回保守默认值（consult + priority=3 + canAutoFinish=false → 转人工），
 * 符合企业级"安全第一"原则。</p>
 */
@Slf4j
@Component
public class IntelligentParserTool {

    private final WorkOrderParser workOrderParser;

    public IntelligentParserTool(WorkOrderParser workOrderParser) {
        this.workOrderParser = workOrderParser;
    }

    /**
     * 智能解析工单。
     */
    public AiParseResult parse(String title, String content) {
        log.info("开始智能解析工单: {}", title);

        try {
            AiParseResult result = workOrderParser.parse(title, content);
            if (result != null) {
                log.info("解析完成: type={}, priority={}, complexity={}, canAutoFinish={}",
                        result.getWorkType(), result.getPriority(), result.getComplexity(), result.getCanAutoFinish());
            }
            return result;
        } catch (Exception e) {
            log.error("智能解析失败，使用默认值", e);
            return buildFallback(title, content);
        }
    }

    private AiParseResult buildFallback(String title, String content) {
        AiParseResult fallback = new AiParseResult();
        fallback.setWorkType("consult");
        fallback.setTypeConfidence(0.5);
        fallback.setPriority(3);
        fallback.setPriorityReason("解析异常兜底");
        fallback.setModule("综合");
        fallback.setKeywords(Collections.emptyList());
        fallback.setSummary(title);
        fallback.setUserDemand(content);
        fallback.setComplexity("complex");
        fallback.setCanAutoFinish(false);
        fallback.setAutoFinishReason("AI解析异常，需人工处理");
        fallback.setSuggestDept("客服部");
        fallback.setNeedUrgent(false);
        return fallback;
    }
}
