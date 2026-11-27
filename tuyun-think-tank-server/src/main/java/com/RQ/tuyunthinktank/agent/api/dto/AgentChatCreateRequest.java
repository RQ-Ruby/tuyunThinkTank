package com.RQ.tuyunthinktank.agent.api.dto;

import lombok.Data;

/** 创建 Agent 会话请求。 */
@Data
public class AgentChatCreateRequest {
    private String title;
    private Long contextSpaceId;
}