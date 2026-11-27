package com.RQ.tuyunthinktank.agent.domain.enums;

public final class AgentToolCallStatus {
    public static final String PENDING = "PENDING";
    public static final String RUNNING = "RUNNING";
    public static final String WAITING_CONFIRMATION = "WAITING_CONFIRMATION";
    public static final String SUCCEEDED = "SUCCEEDED";
    public static final String FAILED = "FAILED";
    public static final String DENIED = "DENIED";
    public static final String CANCELLED = "CANCELLED";

    private AgentToolCallStatus() {
    }
}
