package com.workorder.agent.lc4j.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.workorder.agent.lc4j.agent.ReportGenerator;
import com.workorder.agent.lc4j.entity.WorkOrder;
import com.workorder.agent.lc4j.mapper.WorkOrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * AI 统计复盘工具 —— LangChain4j 重写版。
 *
 * <p>核心变化：LLM 调用从 {@code llmClient.chat()} 替换为 {@code reportGenerator.generateReport()} 和
 * {@code reportGenerator.reviewSingleOrder()}。
 *
 * <pre>
 * 手写版：llmClient.chat(REPORT_SYSTEM_PROMPT, stats)  → 80行 LLM 调用逻辑
 * 框架版：reportGenerator.generateReport(stats)         → 声明式接口，无样板代码
 * </pre>
 *
 * <p>数据统计逻辑（{@code buildStatistics()}）完全保留手写——这纯工程计算，不关 LLM 的事。</p>
 */
@Slf4j
@Component
public class ReviewReportTool {

    private final WorkOrderMapper workOrderMapper;
    private final ReportGenerator reportGenerator;

    public ReviewReportTool(WorkOrderMapper workOrderMapper, ReportGenerator reportGenerator) {
        this.workOrderMapper = workOrderMapper;
        this.reportGenerator = reportGenerator;
    }

    /**
     * 生成周期复盘报告。
     */
    public String generateReport(String reportType, String reportPeriod,
                                 LocalDateTime start, LocalDateTime end) {
        List<WorkOrder> orders = workOrderMapper.selectList(
                new LambdaQueryWrapper<WorkOrder>()
                        .ge(WorkOrder::getCreateTime, start)
                        .le(WorkOrder::getCreateTime, end)
        );

        String stats = buildStatistics(orders, reportType, reportPeriod);

        log.info("开始生成 {} 复盘报告，周期: {}", reportType, reportPeriod);
        try {
            String report = reportGenerator.generateReport(stats);
            if (report == null) {
                log.warn("LLM 不可用，返回统计摘要作为报告");
                return "## " + reportType + "复盘报告（" + reportPeriod + "）\n\n" + stats;
            }
            return report;
        } catch (Exception e) {
            log.warn("LLM 调用失败，返回统计摘要作为报告", e);
            return "## " + reportType + "复盘报告（" + reportPeriod + "）\n\n" + stats;
        }
    }

    /**
     * 对单个工单进行复盘分析。
     */
    public String reviewSingleOrder(WorkOrder order, String extraPrompt) {
        StringBuilder orderInfo = new StringBuilder();
        orderInfo.append("工单编号：").append(order.getOrderNo()).append("\n");
        orderInfo.append("标题：").append(order.getTitle()).append("\n");
        orderInfo.append("内容：").append(order.getContent()).append("\n");
        orderInfo.append("AI分类：").append(order.getWorkType()).append("\n");
        orderInfo.append("优先级：").append(order.getPriority()).append("\n");
        orderInfo.append("状态：").append(order.getStatus()).append("\n");
        orderInfo.append("AI答复：").append(order.getAiAnswer() != null ? order.getAiAnswer() : "无").append("\n");
        if (extraPrompt != null) {
            orderInfo.append("额外说明：").append(extraPrompt).append("\n");
        }

        try {
            String result = reportGenerator.reviewSingleOrder(orderInfo.toString());
            if (result == null) {
                return "LLM 不可用，无法生成复盘分析。工单编号：" + order.getOrderNo();
            }
            return result;
        } catch (Exception e) {
            log.warn("单工单复盘 LLM 调用失败", e);
            return "LLM 调用失败，无法生成复盘分析。工单编号：" + order.getOrderNo();
        }
    }

    private String buildStatistics(List<WorkOrder> orders, String reportType, String reportPeriod) {
        int total = orders.size();
        int finishCount = (int) orders.stream().filter(o -> o.getStatus() == 2).count();
        int aiAutoCount = (int) orders.stream().filter(o -> o.getIsAutoFinish() == 1).count();
        int duplicateCount = (int) orders.stream().filter(o -> o.getIsDuplicate() == 1).count();

        double finishRate = total > 0 ? (double) finishCount / total * 100 : 0;
        double aiRate = total > 0 ? (double) aiAutoCount / total * 100 : 0;

        Map<String, Long> typeDist = orders.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getWorkType() != null ? o.getWorkType() : "未分类",
                        Collectors.counting()
                ));

        Map<Integer, Long> priorityDist = orders.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getPriority() != null ? o.getPriority() : 3,
                        Collectors.counting()
                ));

        Map<String, Long> moduleDist = orders.stream()
                .collect(Collectors.groupingBy(
                        o -> o.getModule() != null ? o.getModule() : "未分类",
                        Collectors.counting()
                ));

        StringBuilder stats = new StringBuilder();
        stats.append("报告类型：").append(reportType).append("\n");
        stats.append("报告周期：").append(reportPeriod).append("\n");
        stats.append("工单总数：").append(total).append("\n");
        stats.append("办结数：").append(finishCount)
                .append("（办结率 ").append(String.format("%.1f", finishRate)).append("%）\n");
        stats.append("AI自动办结数：").append(aiAutoCount)
                .append("（AI办结率 ").append(String.format("%.1f", aiRate)).append("%）\n");
        stats.append("超时数：0\n");
        stats.append("重复工单数：").append(duplicateCount).append("\n\n");

        stats.append("## 工单类型分布\n");
        typeDist.forEach((k, v) -> stats.append("- ").append(k).append(": ").append(v).append(" 单\n"));

        stats.append("\n## 优先级分布\n");
        priorityDist.forEach((k, v) -> {
            String label = switch (k) {
                case 1 -> "紧急";
                case 2 -> "高";
                case 3 -> "中";
                case 4 -> "低";
                default -> "未知";
            };
            stats.append("- ").append(label).append(": ").append(v).append(" 单\n");
        });

        stats.append("\n## 高频业务模块 TOP 5\n");
        moduleDist.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .forEach(e -> stats.append("- ").append(e.getKey()).append(": ").append(e.getValue()).append(" 单\n"));

        return stats.toString();
    }
}
