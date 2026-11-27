package com.RQ.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

/** Agent 工具调用审计视图。 */
@Data
@Builder
public class AgentToolCallVO {
    private Long id;
    private Long turnId;
    private String callId;
    private String toolName;
    private String displayName;
    private String summary;
    private String status;
    private Boolean requiresConfirmation;
    private String errorCode;
    private String errorMessage;
}