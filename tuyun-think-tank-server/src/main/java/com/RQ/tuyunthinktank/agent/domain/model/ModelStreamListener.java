package com.RQ.tuyunthinktank.agent.domain.model;

@FunctionalInterface
public interface ModelStreamListener {
    void onTextDelta(String delta);
}
