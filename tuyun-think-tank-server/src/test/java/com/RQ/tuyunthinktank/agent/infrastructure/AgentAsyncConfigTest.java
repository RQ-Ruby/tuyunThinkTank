package com.RQ.tuyunthinktank.agent.infrastructure;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;

class AgentAsyncConfigTest {

    @Test
    void turnToolAndTitleTasksUseDifferentPools() {
        AgentAsyncConfig config = new AgentAsyncConfig();
        ThreadPoolTaskExecutor turn = (ThreadPoolTaskExecutor) config.agentExecutor();
        ThreadPoolTaskExecutor tool = (ThreadPoolTaskExecutor) config.agentToolExecutor();
        ThreadPoolTaskExecutor title = (ThreadPoolTaskExecutor) config.agentTitleExecutor();
        try {
            assertNotSame(turn, tool);
            assertNotSame(tool, title);
            assertEquals("agent-", turn.getThreadNamePrefix());
            assertEquals("agent-tool-", tool.getThreadNamePrefix());
            assertEquals("agent-title-", title.getThreadNamePrefix());
        } finally {
            turn.shutdown();
            tool.shutdown();
            title.shutdown();
        }
    }
}