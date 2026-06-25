package com.workorder.agent.lc4j.service;

import com.workorder.agent.lc4j.entity.*;

import java.util.*;

public interface ReportService {

    WorkOrderReport generateReport(String reportType, String reportPeriod);
    WorkOrderReport getLatest(String reportType, String reportPeriod);
    List<WorkOrderReport> listAll();
    String reviewSingleOrder(Long orderId, String extraPrompt);
}
