package com.rq.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/** 重新打开会话时需要的完整视图。 */
@Data
@Builder
public class AgentChatDetailVO {
    private AgentChatVO chat;
    private List<AgentMessageVO> messages;
    private AgentFollowupVO followups;
}