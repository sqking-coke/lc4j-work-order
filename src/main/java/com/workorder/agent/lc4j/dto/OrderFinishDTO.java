package com.workorder.agent.lc4j.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderFinishDTO {

    @NotNull(message = "工单ID不能为空")
    private Long orderId;

    private String handlerName;
    private String finishContent;
}
