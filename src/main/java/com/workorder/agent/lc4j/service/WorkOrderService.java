package com.workorder.agent.lc4j.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.*;
import com.workorder.agent.lc4j.dto.*;
import com.workorder.agent.lc4j.entity.*;

public interface WorkOrderService {

    Page<WorkOrder> list(WorkOrderQueryDTO queryDTO);
    WorkOrder detail(Long id);
    WorkOrder getByOrderNo(String orderNo);
}
