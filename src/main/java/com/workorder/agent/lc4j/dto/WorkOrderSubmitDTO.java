package com.workorder.agent.lc4j.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
public class WorkOrderSubmitDTO {

    @NotBlank(message = "工单标题不能为空")
    private String title;

    @NotBlank(message = "工单内容不能为空")
    private String content;

    private String submitUserName;
}
