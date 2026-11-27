package com.RQ.tuyunthinktank.agent.domain.react;

public interface AgentEventSink {
    void publish(String eventType, Object payload);

    void progress(String label);

    void textDelta(String messageId, String delta);
}
