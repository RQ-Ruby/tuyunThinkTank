package com.RQ.tuyunthinktank.agent.domain.react;

import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;

@Data
@Builder
public class AgentTurnContext {
    private AgentActor actor;
    private AgentChat chat;
    private AgentTurn turn;
    private String userMessage;
    private String generationMode;
    private Long pictureId;
    private List<AgentAttachment> attachments;
    private List<AgentTool> tools;
    private AgentEventPublisher eventPublisher;
    private List<AgentSelectionView> selections;
    private String lastBatchSummary;

    public List<AgentAttachment> safeAttachments() {
        return attachments == null ? Collections.emptyList() : attachments;
    }
}
