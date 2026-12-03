package com.RQ.tuyunthinktank.agent.infrastructure.ai;

import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.agent.domain.model.ModelResponse;
import com.RQ.tuyunthinktank.agent.domain.model.ModelToolCall;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.ai.chat.ChatCompletionClient;
import com.RQ.tuyunthinktank.ai.chat.ChatCompletionException;
import com.RQ.tuyunthinktank.ai.chat.ChatCompletionResponse;
import com.RQ.tuyunthinktank.ai.http.AiHttpException;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Agent 专用的 Chat Completions 适配器，保留主模型失败后的回退语义。 */
@Slf4j
@Component
public class AgentModelClient {

    private final TuyunProperties properties;
    private final ObjectMapper objectMapper;
    private final ChatCompletionClient chatClient;

    public AgentModelClient(TuyunProperties properties, ObjectMapper objectMapper,
                            ChatCompletionClient chatClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.chatClient = chatClient;
    }

    public ModelResponse complete(List<Map<String, Object>> messages, List<AgentTool> tools) {
        TuyunProperties.Chat primary = properties.getAi().getChat();
        try {
            return call(primary.getBaseUrl(), primary.getApiKey(), primary.getModel(), messages, tools, 4096);
        } catch (Exception primaryError) {
            log.warn("Agent 主模型调用失败，尝试阿里云回退: {}", primaryError.getMessage());
            TuyunProperties.VisionFallback fallback = properties.getAi().getVisionFallback();
            if (fallback == null || StrUtil.isBlank(fallback.getBaseUrl())
                    || StrUtil.isBlank(fallback.getApiKey()) || StrUtil.isBlank(fallback.getModel())) {
                throw new IllegalStateException("Agent 模型服务不可用", primaryError);
            }
            try {
                return call(fallback.getBaseUrl(), fallback.getApiKey(), fallback.getModel(), messages, tools, 4096);
            } catch (Exception fallbackError) {
                log.error("Agent 阿里云回退模型也失败: {}", fallbackError.getMessage());
                throw new IllegalStateException("Agent 模型服务不可用", fallbackError);
            }
        }
    }

    public String completeText(List<Map<String, Object>> messages, int maxTokens) {
        TuyunProperties.Ai ai = properties.getAi();
        TuyunProperties.Chat primary = ai == null ? null : ai.getChat();
        try {
            ModelResponse response = call(primary.getBaseUrl(), primary.getApiKey(), primary.getModel(),
                    messages, List.of(), maxTokens);
            return requireText(response, "标题总结模型未返回内容");
        } catch (Exception primaryError) {
            log.warn("标题总结主模型调用失败，尝试回退模型: {}", primaryError.getMessage());
            TuyunProperties.VisionFallback fallback = ai == null ? null : ai.getVisionFallback();
            if (fallback == null || StrUtil.isBlank(fallback.getBaseUrl()) || StrUtil.isBlank(fallback.getApiKey())
                    || StrUtil.isBlank(fallback.getModel())) {
                throw new IllegalStateException("标题总结模型服务不可用", primaryError);
            }
            try {
                ModelResponse response = call(fallback.getBaseUrl(), fallback.getApiKey(), fallback.getModel(),
                        messages, List.of(), maxTokens);
                return requireText(response, "标题总结回退模型未返回内容");
            } catch (Exception fallbackError) {
                throw new IllegalStateException("标题总结模型服务不可用", fallbackError);
            }
        }
    }

    private String requireText(ModelResponse response, String errorMessage) {
        if (response == null || StrUtil.isBlank(response.getContent())) {
            throw new IllegalStateException(errorMessage);
        }
        return response.getContent().trim();
    }

    private ModelResponse call(String baseUrl, String apiKey, String model,
                               List<Map<String, Object>> messages, List<AgentTool> tools, int maxTokens) {
        if (StrUtil.isBlank(baseUrl) || StrUtil.isBlank(apiKey) || StrUtil.isBlank(model)) {
            throw new IllegalStateException("Agent 模型配置不完整");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("stream", false);
        body.put("temperature", 0.2D);
        body.put("max_tokens", maxTokens > 0 ? maxTokens : 4096);
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", toToolSchemas(tools));
            body.put("tool_choice", "auto");
        }
        int timeout = (int) Math.max(5000L, properties.getAgent().getModelTimeoutMs());
        try {
            String requestJson = objectMapper.writeValueAsString(body);
            ChatCompletionResponse response = chatClient.complete(baseUrl, apiKey, requestJson, timeout);
            ModelResponse result = new ModelResponse();
            result.setContent(response.content());
            result.setFinishReason(response.finishReason());
            result.setPromptTokens(response.promptTokens());
            result.setCompletionTokens(response.completionTokens());
            if (response.hasToolCalls()) {
                List<ModelToolCall> calls = new ArrayList<>();
                for (var toolCall : response.toolCalls()) {
                    ModelToolCall call = new ModelToolCall();
                    call.setId(toolCall.id());
                    call.setName(toolCall.name());
                    call.setArguments(toolCall.arguments());
                    calls.add(call);
                }
                result.setToolCalls(calls);
            }
            return result;
        } catch (AiHttpException e) {
            if (e.getStatusCode() > 0) {
                throw new IllegalStateException("模型返回 HTTP " + e.getStatusCode(), e);
            }
            throw new IllegalStateException("模型请求失败: " + e.getMessage(), e);
        } catch (ChatCompletionException e) {
            throw new IllegalStateException(e.getMessage(), e);
        } catch (IllegalStateException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("模型请求失败: " + e.getMessage(), e);
        }
    }

    /** 将内部工具描述转换为 OpenAI function tools。 */
    private List<Map<String, Object>> toToolSchemas(List<AgentTool> tools) {
        List<Map<String, Object>> schemas = new ArrayList<>();
        for (AgentTool tool : tools) {
            if (tool == null || tool.descriptor() == null) {
                continue;
            }
            Map<String, Object> function = new LinkedHashMap<>();
            function.put("name", tool.descriptor().getName());
            function.put("description", tool.descriptor().getDescription());
            function.put("parameters", tool.descriptor().getInputSchema());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("type", "function");
            item.put("function", function);
            schemas.add(item);
        }
        return schemas;
    }
}