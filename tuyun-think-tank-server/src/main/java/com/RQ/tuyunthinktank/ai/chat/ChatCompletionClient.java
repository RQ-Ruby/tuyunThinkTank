package com.RQ.tuyunthinktank.ai.chat;

import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.ai.http.AiHttpClient;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** 执行 OpenAI-compatible Chat Completions 并解析通用响应结构。 */
@Component
public class ChatCompletionClient {
    private static final String CHAT_COMPLETIONS_PATH = "/chat/completions";

    private final AiHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public ChatCompletionClient(AiHttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    public ChatCompletionResponse complete(String baseUrl, String apiKey,
                                           String requestJson, int timeoutMs) {
        String responseBody = httpClient.postJson(chatEndpoint(baseUrl), apiKey, requestJson, timeoutMs);
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.isEmpty()) {
                throw new ChatCompletionException(ChatCompletionException.Reason.NO_CHOICES, "模型未返回 choices");
            }
            JsonNode choice = choices.get(0);
            JsonNode message = choice.path("message");
            JsonNode usage = root.path("usage");
            return new ChatCompletionResponse(
                    textOrNull(message.path("content")),
                    textOrNull(choice.path("finish_reason")),
                    parseToolCalls(message.path("tool_calls")),
                    usage.path("prompt_tokens").asInt(0),
                    usage.path("completion_tokens").asInt(0)
            );
        } catch (ChatCompletionException e) {
            throw e;
        } catch (Exception e) {
            throw new ChatCompletionException(ChatCompletionException.Reason.INVALID_RESPONSE, "模型响应解析失败", e);
        }
    }

    String chatEndpoint(String baseUrl) {
        String base = StrUtil.removeSuffix(baseUrl.trim(), "/");
        return base.endsWith(CHAT_COMPLETIONS_PATH) ? base : base + CHAT_COMPLETIONS_PATH;
    }

    private List<ChatToolCall> parseToolCalls(JsonNode toolCalls) {
        if (!toolCalls.isArray()) {
            return List.of();
        }
        List<ChatToolCall> calls = new ArrayList<>();
        for (JsonNode node : toolCalls) {
            JsonNode function = node.path("function");
            calls.add(new ChatToolCall(
                    textOrNull(node.path("id")),
                    textOrNull(function.path("name")),
                    function.path("arguments").asText("{}")
            ));
        }
        return calls;
    }

    private String textOrNull(JsonNode node) {
        return node.isMissingNode() || node.isNull() ? null : node.asText();
    }
}