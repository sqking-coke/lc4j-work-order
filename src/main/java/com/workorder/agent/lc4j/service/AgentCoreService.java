package com.workorder.agent.lc4j.service;

import com.workorder.agent.lc4j.entity.WorkOrder;

public interface AgentCoreService {

    WorkOrder submitAndProcess(String title, String content, String submitUserName);
    WorkOrder manualFinish(Long orderId, String handlerName, String finishContent);
    WorkOrder closeOrder(Long orderId, String operator);
}
