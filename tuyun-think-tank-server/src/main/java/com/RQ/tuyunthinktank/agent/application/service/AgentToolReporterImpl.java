package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** 工具执行期间的候选、选择和确认事件出口。 */
@Service
public class AgentToolReporterImpl implements AgentToolReporter {

    @Resource
    private AgentCandidateService candidateService;

    @Resource
    private AgentEventPublisher eventPublisher;

    @Override
    public Map<String, Object> publishCandidates(ToolContext context, String sourceTool, String title,
                                                 Map<String, Object> scope, List<CandidatePicture> pictures) {
        return candidateService.publish(context, sourceTool, title, scope, pictures);
    }

    @Override
    public void publishSelection(ToolContext context, Map<String, Object> selection) {
        if (context != null && context.getTurn() != null) {
            eventPublisher.publish(context.getTurn().getId(), "selection.updated", selection);
        }
    }

    @Override
    public void publishConfirmation(ToolContext context, ToolResult result) {
        if (context != null && context.getTurn() != null) {
            eventPublisher.publish(context.getTurn().getId(), "confirmation.required", Map.of(
                    "message", result.getMessage(),
                    "payload", result.getConfirmationPayload() == null ? Collections.emptyMap() : result.getConfirmationPayload()
            ));
        }
    }
}