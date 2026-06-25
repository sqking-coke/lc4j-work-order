package com.workorder.agent.lc4j.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "agent.thread-pool")
public class AgentConfig {

    private int coreSize = 4;
    private int maxSize = 8;
    private int queueCapacity = 200;
    private int keepAliveSeconds = 60;
    private String threadNamePrefix = "agent-task-";
    private int awaitTerminationSeconds = 30;
}
