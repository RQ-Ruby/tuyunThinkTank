package com.rq.tuyunthinktank.agent.domain.tool;

import java.util.List;

public interface ToolRegistry {
    List<AgentTool> enabledTools(com.rq.tuyunthinktank.agent.domain.model.AgentActor actor);

    AgentTool find(String toolName);

    boolean isEnabled(String toolName);

    void syncConfigs();
}
