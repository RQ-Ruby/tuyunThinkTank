package com.RQ.tuyunthinktank.agent.domain.tool;

import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
@Builder
public class ToolContext {
    private AgentActor actor;
    private AgentChat chat;
    private AgentTurn turn;
    private AgentToolCall toolCall;
    private Long pictureId;
    private List<AgentAttachment> attachments;
    private ObjectMapper objectMapper;
    private AgentToolReporter reporter;

    public List<AgentAttachment> safeAttachments() {
        return attachments == null ? Collections.emptyList() : attachments;
    }
}
