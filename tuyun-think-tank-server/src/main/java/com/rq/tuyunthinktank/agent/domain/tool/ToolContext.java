package com.rq.tuyunthinktank.agent.domain.tool;

import com.rq.tuyunthinktank.agent.domain.model.AgentActor;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import lombok.Builder;
import lombok.Data;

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
}
