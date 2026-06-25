package com.workorder.agent.lc4j.dto;

import lombok.*;

@Data
public class WorkOrderQueryDTO {

    private String workType;
    private Integer priority;
    private Integer status;
    private String module;
    private Long handlerUserId;
    private String deptName;
    private String keyword;
    private Integer isAutoFinish;
    private String startTime;
    private String endTime;
    private Integer page = 1;
    private Integer pageSize = 20;
}
