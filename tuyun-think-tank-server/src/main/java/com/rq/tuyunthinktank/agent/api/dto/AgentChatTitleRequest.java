package com.rq.tuyunthinktank.agent.api.dto;

import lombok.Data;

/** 修改 Agent 会话标题请求。 */
@Data
public class AgentChatTitleRequest {
    private String title;
}