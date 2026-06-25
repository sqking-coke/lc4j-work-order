package com.workorder.agent.lc4j.dto;

import lombok.*;

@Data
public class OrderReviewDTO {

    private Long orderId;
    private String extraPrompt;
}
