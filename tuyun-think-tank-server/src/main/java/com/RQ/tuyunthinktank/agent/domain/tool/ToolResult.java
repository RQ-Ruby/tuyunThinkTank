package com.RQ.tuyunthinktank.agent.domain.tool;

import com.RQ.tuyunthinktank.agent.domain.enums.AgentResultStatus;
import lombok.Builder;
import lombok.Data;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@Builder
public class ToolResult {
    private String status;
    private String message;
    private Map<String, Object> data;
    private Map<String, Object> display;
    private String errorCode;
    private boolean retryable;
    private boolean confirmationRequired;
    private String idempotencyKey;
    private Long businessResultId;
    private Object confirmationPayload;

    public static ToolResult ok(String message, Map<String, Object> data) {
        return ToolResult.builder()
                .status(AgentResultStatus.OK)
                .message(message)
                .data(data == null ? new LinkedHashMap<>() : data)
                .build();
    }

    public static ToolResult clarification(String message) {
        return ToolResult.builder()
                .status(AgentResultStatus.NEED_CLARIFICATION)
                .message(message)
                .data(new LinkedHashMap<>())
                .build();
    }

    public static ToolResult denied(String message) {
        return ToolResult.builder()
                .status(AgentResultStatus.DENIED)
                .message(message)
                .errorCode("NO_AUTH")
                .data(new LinkedHashMap<>())
                .build();
    }

    public static ToolResult denied(String message, String errorCode) {
        return ToolResult.builder()
                .status(AgentResultStatus.DENIED)
                .message(message)
                .errorCode(errorCode)
                .data(new LinkedHashMap<>())
                .build();
    }

    public static ToolResult failed(String message, String errorCode, boolean retryable) {
        return ToolResult.builder()
                .status(retryable ? AgentResultStatus.RETRYABLE_ERROR : AgentResultStatus.FAILED)
                .message(message)
                .errorCode(errorCode)
                .retryable(retryable)
                .data(new LinkedHashMap<>())
                .build();
    }

    public static ToolResult confirmation(String message, Object payload) {
        return ToolResult.builder()
                .status(AgentResultStatus.NEED_CONFIRMATION)
                .message(message)
                .confirmationRequired(true)
                .confirmationPayload(payload)
                .data(new LinkedHashMap<>())
                .build();
    }
}
