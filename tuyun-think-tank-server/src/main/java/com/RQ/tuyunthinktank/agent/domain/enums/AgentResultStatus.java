package com.RQ.tuyunthinktank.agent.domain.enums;

public final class AgentResultStatus {
    public static final String OK = "OK";
    public static final String WARNING = "WARNING";
    public static final String NEED_CLARIFICATION = "NEED_CLARIFICATION";
    public static final String NEED_CONFIRMATION = "NEED_CONFIRMATION";
    public static final String DENIED = "DENIED";
    public static final String NOT_FOUND = "NOT_FOUND";
    public static final String DEPENDENCY_UNAVAILABLE = "DEPENDENCY_UNAVAILABLE";
    public static final String RETRYABLE_ERROR = "RETRYABLE_ERROR";
    public static final String FAILED = "FAILED";

    private AgentResultStatus() {
    }

    public static boolean isSuccess(String status) {
        return OK.equals(status) || WARNING.equals(status);
    }
}
