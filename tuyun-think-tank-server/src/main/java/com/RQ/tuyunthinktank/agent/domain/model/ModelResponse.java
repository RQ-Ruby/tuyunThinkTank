package com.RQ.tuyunthinktank.agent.domain.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class ModelResponse {
    private String content;
    private String finishReason;
    private List<ModelToolCall> toolCalls = new ArrayList<>();
    private int promptTokens;
    private int completionTokens;

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
