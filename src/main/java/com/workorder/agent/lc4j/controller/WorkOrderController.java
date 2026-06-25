package com.workorder.agent.lc4j.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.workorder.agent.lc4j.dto.ApiResponse;
import com.workorder.agent.lc4j.dto.OrderFinishDTO;
import com.workorder.agent.lc4j.dto.OrderReviewDTO;
import com.workorder.agent.lc4j.dto.WorkOrderQueryDTO;
import com.workorder.agent.lc4j.dto.WorkOrderSubmitDTO;
import com.workorder.agent.lc4j.entity.WorkOrder;
import com.workorder.agent.lc4j.service.AgentCoreService;
import com.workorder.agent.lc4j.service.ReportService;
import com.workorder.agent.lc4j.service.WorkOrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/agent/work/order")
@RequiredArgsConstructor
public class WorkOrderController {

    private final AgentCoreService agentCoreService;
    private final WorkOrderService workOrderService;
    private final ReportService reportService;

    @PostMapping("/submit")
    public ApiResponse<WorkOrder> submit(@Valid @RequestBody WorkOrderSubmitDTO dto) {
        WorkOrder order = agentCoreService.submitAndProcess(
                dto.getTitle(), dto.getContent(), dto.getSubmitUserName());
        return ApiResponse.ok(order);
    }

    @GetMapping("/list")
    public ApiResponse<Page<WorkOrder>> list(WorkOrderQueryDTO queryDTO) {
        Page<WorkOrder> page = workOrderService.list(queryDTO);
        return ApiResponse.ok(page);
    }

    @GetMapping("/detail/{id}")
    public ApiResponse<WorkOrder> detail(@PathVariable Long id) {
        WorkOrder order = workOrderService.detail(id);
        if (order == null) {
            return ApiResponse.fail("工单不存在");
        }
        return ApiResponse.ok(order);
    }

    @PostMapping("/finish")
    public ApiResponse<WorkOrder> finish(@Valid @RequestBody OrderFinishDTO dto) {
        String handlerName = dto.getHandlerName() != null ? dto.getHandlerName() : "管理员";
        String finishContent = dto.getFinishContent() != null ? dto.getFinishContent() : "";
        WorkOrder order = agentCoreService.manualFinish(dto.getOrderId(), handlerName, finishContent);
        return ApiResponse.ok(order);
    }

    @PostMapping("/close/{id}")
    public ApiResponse<WorkOrder> close(@PathVariable Long id,
                                         @RequestParam(defaultValue = "管理员") String operator) {
        WorkOrder order = agentCoreService.closeOrder(id, operator);
        return ApiResponse.ok(order);
    }

    @PostMapping("/review")
    public ApiResponse<String> review(@RequestBody OrderReviewDTO dto) {
        String review = reportService.reviewSingleOrder(dto.getOrderId(), dto.getExtraPrompt());
        return ApiResponse.ok(review);
    }
}
