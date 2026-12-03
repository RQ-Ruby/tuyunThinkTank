package com.rq.tuyunthinktank.agent.infrastructure;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/** Agent 轮次、工具和标题任务使用独立线程池，避免相互占满后形成等待环。 */
@Configuration
public class AgentAsyncConfig {

    @Bean("agentExecutor")
    public Executor agentExecutor() {
        return buildExecutor("agent-", 2, 6, 100);
    }

    @Bean("agentToolExecutor")
    public Executor agentToolExecutor() {
        return buildExecutor("agent-tool-", 2, 6, 100);
    }

    @Bean("agentTitleExecutor")
    public Executor agentTitleExecutor() {
        return buildExecutor("agent-title-", 1, 2, 20);
    }

    private Executor buildExecutor(String prefix, int corePoolSize, int maxPoolSize, int queueCapacity) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix(prefix);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.initialize();
        return executor;
    }
}