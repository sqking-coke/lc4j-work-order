package com.workorder.agent.lc4j.agent;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * RAG 知识库答疑 AiServices 接口 —— 替代手写版 RagKnowledgeTool 中的 LLM 生成调用。
 *
 * <p>手写版在 TF-IDF 检索后调用 {@code llmClient.chat(systemPrompt, userPrompt)}
 * 生成答复。框架版将 LLM 调用声明为 AiServices 接口，检索逻辑仍保留手写。</p>
 *
 * <p>设计意图：检索（TF-IDF 相似度计算）保留手写——这是算法逻辑，不是 LLM 框架的事。
 * 生成（基于检索结果写答复）交给 AiServices。</p>
 */
public interface KnowledgeAssistant {

    @SystemMessage("""
            你是一个专业的企业客服与运维助手。请根据以下知识库内容，准确、简洁地回答用户问题。
            要求：
            1. 严格基于提供的知识库内容回答，不编造信息
            2. 回答清晰有条理，可分点列出操作步骤
            3. 如果知识库无法完全覆盖问题，请如实说明并给出进一步建议
            4. 回答结尾加上「以上答复由AI自动生成，仅供参考」
            """)
    @UserMessage("知识库内容：\n{{context}}\n\n用户问题：{{question}}")
    String answer(@V("context") String context, @V("question") String question);
}
