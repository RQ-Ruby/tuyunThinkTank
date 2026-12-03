package com.rq.tuyunthinktank.agent.api.dto;

import lombok.Data;

/** 写操作确认请求。 */
@Data
public class AgentConfirmationRequest {
    private Long toolCallId;
    private String token;
    private Boolean confirmed;
    private String note;
}