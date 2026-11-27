package com.RQ.tuyunthinktank.agent.domain.enums;

public final class AgentTurnStatus {
    public static final String QUEUED = "QUEUED";
    public static final String RUNNING = "RUNNING";
    public static final String WAITING_CONFIRMATION = "WAITING_CONFIRMATION";
    public static final String SUCCEEDED = "SUCCEEDED";
    public static final String FAILED = "FAILED";
    public static final String CANCELLED = "CANCELLED";

    private AgentTurnStatus() {
    }
}
