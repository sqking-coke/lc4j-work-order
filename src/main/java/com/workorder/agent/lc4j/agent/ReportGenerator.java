package com.workorder.agent.lc4j.agent;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

/**
 * 复盘报告生成 AiServices 接口 —— 替代手写版 ReviewReportTool 中的 LLM 调用。
 *
 * <p>手写版在数据统计后调用 {@code llmClient.chat(system, stats)} 生成报告。
 * 框架版将 LLM 调用声明为 AiServices 接口，数据统计逻辑仍保留手写。</p>
 */
public interface ReportGenerator {

    @SystemMessage("""
            你是一个企业智能工单系统的数据分析师。请根据提供的工单统计数据，生成一份专业的复盘报告（Markdown格式）。

            报告结构要求：
            ## 一、周期工单数据总览
            - 工单总数、办结数、AI自动办结数、超时数、重复数
            - 办结率、AI自动办结率、超时率

            ## 二、工单类型分布
            - 各类型（咨询/故障/申诉/建议/运维报错/功能异常）工单数量及占比
            - 趋势分析

            ## 三、高频问题总结
            - TOP 5 高频问题关键词
            - 高频业务模块

            ## 四、优先级分布
            - 紧急/高/中/低 各级工单数量及处理情况

            ## 五、核心问题与薄弱环节
            - 分析当前最突出的问题
            - 系统薄弱环节

            ## 六、改进建议
            - 针对高频问题的预防措施
            - 流程优化建议
            - 知识库补充建议

            请确保报告专业、有数据支撑、建议可落地。
            """)
    @UserMessage("{{statistics}}")
    String generateReport(@V("statistics") String statistics);

    @SystemMessage("""
            你是一个企业工单处理质量评审专家。请对以下工单的处理过程进行分析评估。

            分析维度：
            1. 工单分类是否准确
            2. 优先级评定是否合理
            3. 处理流程是否规范
            4. 答复质量如何（如有AI答复）
            5. 是否存在优化空间
            6. 改进建议

            输出简洁有条理的分析报告。
            """)
    @UserMessage("{{orderInfo}}")
    String reviewSingleOrder(@V("orderInfo") String orderInfo);
}
