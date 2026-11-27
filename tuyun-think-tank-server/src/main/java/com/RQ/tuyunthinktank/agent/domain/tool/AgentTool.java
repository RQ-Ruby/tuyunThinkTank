package com.RQ.tuyunthinktank.agent.domain.tool;

import java.util.Map;

public interface AgentTool {
    ToolDescriptor descriptor();

    ToolResult execute(ToolContext context, Map<String, Object> arguments) throws Exception;
}
