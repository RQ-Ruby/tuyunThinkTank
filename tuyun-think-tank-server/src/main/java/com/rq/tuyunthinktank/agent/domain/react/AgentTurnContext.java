package com.rq.tuyunthinktank.agent.domain.react;

import com.rq.tuyunthinktank.agent.domain.model.AgentActor;
import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import lombok.Builder;
import lombok.Data;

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
    private List<AgentSelectionView> selections;
    private String lastBatchSummary;
}
