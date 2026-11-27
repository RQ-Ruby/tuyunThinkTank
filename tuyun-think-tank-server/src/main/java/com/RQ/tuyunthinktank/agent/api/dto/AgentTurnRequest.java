package com.RQ.tuyunthinktank.agent.api.dto;

import lombok.Data;

import java.util.List;

/** 发起一轮 Agent 对话的请求。 */
@Data
public class AgentTurnRequest {
    private String message;
    private String clientRequestId;
    private Long contextSpaceId;
    private List<String> attachmentIds;
}