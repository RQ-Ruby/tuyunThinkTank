package com.RQ.tuyunthinktank.agent.infrastructure.ai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import com.RQ.tuyunthinktank.agent.domain.model.ModelResponse;
import com.RQ.tuyunthinktank.agent.domain.model.ModelToolCall;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OpenAI-compatible Chat Completions 客户端。
 *
 * <p>ReAct 的第一步是把系统身份、历史对话、工具 Schema 和用户目标交给模型；
 * 模型返回 tool_calls 时由引擎执行工具，再把结果作为 tool message 交回模型，
 * 直到模型给出最终回答或命中预算。</p>
 */
@Slf4j
@Component
public class AgentModelClient {

    @Resource
    private TuyunProperties properties;

    @Resource
    private ObjectMapper objectMapper;

    /**
     * 调用主模型，失败时回退到已配置的阿里云视觉模型。
     * 这里不把响应体打进日志，避免图片 URL 或供应商错误细节污染日志。
     */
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

    /**
     * 使用无工具、小上下文的文本调用。标题总结等辅助任务不携带工具 Schema，
     * 避免模型把会话摘要误当成一次图库操作。
     */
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
        String endpoint = StrUtil.removeSuffix(baseUrl.trim(), "/") + "/chat/completions";
        int timeout = (int) Math.max(5000L, properties.getAgent().getModelTimeoutMs());
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + apiKey)
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(objectMapper.writeValueAsString(body))
                .timeout(timeout)
                .execute()) {
            if (!response.isOk()) {
                throw new IllegalStateException("模型返回 HTTP " + response.getStatus());
            }
            JsonNode root = objectMapper.readTree(response.body());
            JsonNode choices = root.path("choices");
            if (!choices.isArray() || choices.size() == 0) {
                throw new IllegalStateException("模型未返回 choices");
            }
            JsonNode choice = choices.get(0);
            JsonNode message = choice.path("message");
            ModelResponse result = new ModelResponse();
            result.setContent(message.path("content").isMissingNode() || message.path("content").isNull()
                    ? null : message.path("content").asText());
            result.setFinishReason(choice.path("finish_reason").asText(null));
            JsonNode usage = root.path("usage");
            result.setPromptTokens(usage.path("prompt_tokens").asInt(0));
            result.setCompletionTokens(usage.path("completion_tokens").asInt(0));
            JsonNode toolCalls = message.path("tool_calls");
            if (toolCalls.isArray()) {
                List<ModelToolCall> calls = new ArrayList<>();
                for (JsonNode node : toolCalls) {
                    JsonNode function = node.path("function");
                    ModelToolCall call = new ModelToolCall();
                    call.setId(node.path("id").asText(null));
                    call.setName(function.path("name").asText(null));
                    call.setArguments(function.path("arguments").asText("{}"));
                    calls.add(call);
                }
                result.setToolCalls(calls);
            }
            return result;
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