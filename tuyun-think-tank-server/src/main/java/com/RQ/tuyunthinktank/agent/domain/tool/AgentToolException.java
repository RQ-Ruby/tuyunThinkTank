package com.RQ.tuyunthinktank.agent.domain.tool;

public class AgentToolException extends RuntimeException {
    private final String code;
    private final boolean retryable;

    public AgentToolException(String code, String message, boolean retryable) {
        super(message);
        this.code = code;
        this.retryable = retryable;
    }

    public String getCode() {
        return code;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
