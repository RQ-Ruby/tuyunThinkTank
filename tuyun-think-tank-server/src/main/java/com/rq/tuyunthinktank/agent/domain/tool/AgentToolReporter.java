package com.rq.tuyunthinktank.agent.domain.tool;

import java.util.List;
import java.util.Map;

public interface AgentToolReporter {
    Map<String, Object> publishCandidates(ToolContext context, String sourceTool, String title,
                                         Map<String, Object> scope, List<CandidatePicture> pictures);
}