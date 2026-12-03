package com.RQ.tuyunthinktank.ai.chat;

import java.util.List;

/** OpenAI-compatible Chat Completions 的稳定内部响应。 */
public record ChatCompletionResponse(
        String content,
        String finishReason,
        List<ChatToolCall> toolCalls,
        int promptTokens,
        int completionTokens
) {
    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}