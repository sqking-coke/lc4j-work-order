package com.workorder.agent.lc4j;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * LangChain4j 重写版 · 智能工单处理 Agent 启动类。
 */
@EnableAsync
@EnableScheduling
@SpringBootApplication
public class Lc4jWorkOrderApplication {

    public static void main(String[] args) {
        SpringApplication.run(Lc4jWorkOrderApplication.class, args);
    }
}
