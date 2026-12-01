package com.RQ.tuyunthinktank.agent.application.engine;

import com.RQ.tuyunthinktank.agent.application.service.AgentChatService;
import com.RQ.tuyunthinktank.agent.application.service.AgentToolRegistry;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentResultStatus;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentTurnStatus;
import com.RQ.tuyunthinktank.agent.domain.model.ModelResponse;
import com.RQ.tuyunthinktank.agent.domain.model.ModelToolCall;
import com.RQ.tuyunthinktank.agent.domain.react.AgentTurnContext;
import com.RQ.tuyunthinktank.agent.domain.react.ReActEngine;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.agent.infrastructure.ai.AgentModelClient;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentToolCallMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/** 使用 OpenAI-compatible tool_calls 的薄 ReAct 状态机。 */
@Slf4j
@Service
public class AgentReActEngine implements ReActEngine {
    private static final String SAFE_TURN_FAILURE_MESSAGE =
            "暂时无法处理这个请求，请补充图片、空间或用途后重试";
    private static final String SAFE_TOOL_FAILURE_MESSAGE =
            "暂时无法完成这项操作，请补充图片、空间或用途后重试";

    @Resource private AgentModelClient modelClient;
    @Resource private AgentPromptBuilder promptBuilder;
    @Resource private AgentChatService chatService;
    @Resource private AgentToolRegistry registry;
    @Resource private AgentToolReporter reporter;
    @Resource private AgentEventPublisher eventPublisher;
    @Resource private AgentToolCallMapper toolCallMapper;
    @Resource private AgentTurnMapper turnMapper;
    @Resource private TuyunProperties properties;
    @Resource private ObjectMapper objectMapper;
    @Resource(name = "agentExecutor") private Executor agentExecutor;

    @Override
    public void run(AgentTurnContext context) {
        if (context == null || context.getTurn() == null || context.getChat() == null || context.getActor() == null) {
            throw new IllegalArgumentException("Agent 轮次上下文不完整");
        }
        AgentTurn turn = context.getTurn();
        long deadline = System.currentTimeMillis() + properties.getAgent().getTurnMaxDurationMs();
        List<AgentTool> tools = context.getTools() == null ? registry.enabledTools(context.getActor()) : context.getTools();
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content", promptBuilder.build(context.getActor(), context.getChat(),
                context.getUserMessage(), context.getSelections(), context.getLastBatchSummary(),
                context.getPictureId(), context.getAttachments(), tools)));
        messages.addAll(chatService.modelHistory(context.getChat().getId(), properties.getAgent().getMaxHistoryMessages()));
        boolean followupsWritten = false;
        int modelCalls = 0;
        int steps = 0;
        try {
            eventPublisher.publish(turn.getId(), "turn.started", Map.of(
                    "chatId", context.getChat().getId(), "turnId", turn.getId(), "turnNo", turn.getTurnNo()));
            while (modelCalls < properties.getAgent().getMaxModelCalls()
                    && steps < properties.getAgent().getMaxToolSteps()
                    && System.currentTimeMillis() < deadline) {
                eventPublisher.publish(turn.getId(), "progress", Map.of("label", "正在查找合适的图片", "phase", "MODEL"));
                if (isCancelled(turn.getId())) { eventPublisher.complete(turn.getId()); return; }
                ModelResponse response = modelClient.complete(messages, tools);
                modelCalls++;
                if (isCancelled(turn.getId())) { eventPublisher.complete(turn.getId()); return; }
                turn.setModelCallCount(modelCalls);
                turn.setStepCount(steps);
                turn.setPromptTokens((turn.getPromptTokens() == null ? 0 : turn.getPromptTokens()) + response.getPromptTokens());
                turn.setCompletionTokens((turn.getCompletionTokens() == null ? 0 : turn.getCompletionTokens()) + response.getCompletionTokens());
                turn.setModel(response.getFinishReason());
                turnMapper.updateById(turn);
                if (response.hasToolCalls()) {
                    messages.add(assistantToolCallMessage(response));
                    for (ModelToolCall call : response.getToolCalls()) {
                        steps++;
                        ToolCallOutcome outcome = executeToolCall(context, call, steps, tools);
                        messages.add(toolMessage(call.getId(), outcome.result));
                        if (AgentResultStatus.isSuccess(outcome.result.getStatus())
                                && "set_followups".equals(call.getName())) followupsWritten = true;
                        if (outcome.waitingConfirmation) {
                            turn.setStatus(AgentTurnStatus.WAITING_CONFIRMATION);
                            turn.setStepCount(steps);
                            turnMapper.updateById(turn);
                            return;
                        }
                    }
                    continue;
                }
                String finalText = response.getContent();
                if (finalText == null || finalText.isBlank()) {
                    finalText = "我已处理完这次请求，但没有生成可展示的答案。你可以补充更具体的图库、主题或用途。";
                }
                chatService.persistAssistant(context.getChat().getId(), turn.getId(), finalText);
                emitAnswer(context.getTurn().getId(), finalText);
                if (!followupsWritten) {
                    writeFallbackFollowups(context, tools);
                }
                turn.setStatus(AgentTurnStatus.SUCCEEDED);
                turn.setStepCount(steps);
                turnMapper.updateById(turn);
                eventPublisher.publish(turn.getId(), "turn.completed", Map.of(
                        "turnId", turn.getId(), "steps", steps, "modelCalls", modelCalls));
                eventPublisher.complete(turn.getId());
                return;
            }
            fail(context, "TURN_BUDGET_EXHAUSTED", "本轮工具或模型调用次数已达上限，请缩小范围后重试");
        } catch (Exception e) {
            log.warn("Agent 轮次执行失败，turnId={}", turn.getId(), e);
            fail(context, "TURN_FAILED", SAFE_TURN_FAILURE_MESSAGE);
        }
    }

    private ToolCallOutcome executeToolCall(AgentTurnContext context, ModelToolCall call, int step,
                                            List<AgentTool> tools) {
        String name = call.getName();
        Map<String, Object> args = parseArgs(call.getArguments());
        AgentTool tool = tools.stream().filter(item -> item.descriptor().getName().equals(name)).findFirst().orElse(null);
        if (tool == null) {
            ToolResult denied = ToolResult.denied("工具不可用或当前账号无权使用：" + name);
            return new ToolCallOutcome(denied, false);
        }
        ToolDescriptor descriptor = tool.descriptor();
        if ("upload_draft".equals(name) && context.getAttachments() != null && !context.getAttachments().isEmpty()
                && (args.get("attachmentId") == null || String.valueOf(args.get("attachmentId")).isBlank())) {
            Map<String, Object> enriched = new LinkedHashMap<>(args);
            enriched.put("attachmentId", context.getAttachments().get(0).getId());
            args = enriched;
        }
        if (descriptor.isRequiresConfirmation()) {
            AgentToolCall pending = saveWaitingCall(context, call, step, descriptor, args);
            eventPublisher.publish(context.getTurn().getId(), "confirmation.required", Map.of(
                    "toolCallId", pending.getId(), "token", pending.getConfirmationToken(),
                    "toolName", name, "displayName", descriptor.getDisplayName(),
                    "message", "这个操作需要确认", "arguments", args, "payload", args));
            return new ToolCallOutcome(ToolResult.confirmation("这个操作需要确认", args), true);
        }
        String dedupe = digest(context.getTurn().getId() + "|" + name + "|" + canonical(args));
        AgentToolCall existing = toolCallMapper.selectOne(new QueryWrapper<AgentToolCall>()
                .eq("turnId", context.getTurn().getId()).eq("dedupeKey", dedupe).last("LIMIT 1"));
        if (existing != null && (AgentTurnStatus.SUCCEEDED.equals(existing.getStatus())
                || "WAITING_CONFIRMATION".equals(existing.getStatus()))) {
            return new ToolCallOutcome(ToolResult.ok("已复用本轮之前的工具结果",
                    Map.of("resultJson", existing.getResultJson() == null ? "{}" : existing.getResultJson())),
                    "WAITING_CONFIRMATION".equals(existing.getStatus()));
        }
        AgentToolCall row = existing == null ? new AgentToolCall() : existing;
        row.setChatId(context.getChat().getId()); row.setTurnId(context.getTurn().getId()); row.setStepNo(step);
        row.setCallId(call.getId() == null || call.getId().isBlank() ? "call_" + java.util.UUID.randomUUID().toString().replace("-", "") : call.getId());
        row.setToolName(name); row.setArgumentJson(toJson(args)); row.setArgumentDigest(dedupe);
        row.setDedupeKey(dedupe); row.setIdempotencyKey(descriptor.isReadOnly() ? null : digest(context.getActor().getUserId() + ":" + context.getTurn().getClientRequestId() + ":" + name + ":" + canonical(args)));
        row.setStatus("RUNNING"); row.setDisplayName(descriptor.getDisplayName());
        row.setRequiresConfirmation(descriptor.isRequiresConfirmation() ? 1 : 0); row.setStartedAt(new Date());
        if (row.getId() == null) toolCallMapper.insert(row); else toolCallMapper.updateById(row);
        if (!descriptor.isInternal()) {
            eventPublisher.publish(context.getTurn().getId(), "tool.call.started", Map.of(
                    "toolCallId", row.getId(), "callId", row.getCallId(), "toolName", name,
                    "displayName", descriptor.getDisplayName(), "arguments", safeArgs(args)));
        }
        ToolContext toolContext = ToolContext.builder().actor(context.getActor()).chat(context.getChat())
                .turn(context.getTurn()).toolCall(row).attachments(context.getAttachments())
                .objectMapper(objectMapper).reporter(reporter).build();
        ToolResult result;
        try {
            result = runWithTimeout(tool, toolContext, args, descriptor.getTimeoutMs());
            row.setStatus(AgentResultStatus.isSuccess(result.getStatus()) ? "SUCCEEDED" : "FAILED");
        } catch (TimeoutException e) {
            result = ToolResult.failed("工具执行超时，请稍后重试", "TOOL_TIMEOUT", true);
            row.setStatus("FAILED");
        } catch (Exception e) {
            log.warn("Agent 工具执行失败，tool={}", name, e);
            result = ToolResult.failed(SAFE_TOOL_FAILURE_MESSAGE, "TOOL_ERROR", true);
            row.setStatus("FAILED");
        }
        row.setResultJson(toJson(result)); row.setSummary(trim(result.getMessage(), 512));
        row.setErrorCode(result.getErrorCode()); row.setErrorMessage(AgentResultStatus.isSuccess(result.getStatus()) ? null : trim(result.getMessage(), 1024));
        row.setBusinessResultId(result.getBusinessResultId()); row.setFinishedAt(new Date());
        if (result.isConfirmationRequired()) {
            row.setStatus("WAITING_CONFIRMATION"); row.setConfirmationToken(java.util.UUID.randomUUID().toString());
            row.setConfirmationStatus("PENDING");
            toolCallMapper.updateById(row);
            eventPublisher.publish(context.getTurn().getId(), "confirmation.required", Map.of(
                    "toolCallId", row.getId(), "token", row.getConfirmationToken(), "toolName", name,
                    "displayName", descriptor.getDisplayName(), "message", result.getMessage(),
                    "payload", result.getConfirmationPayload() == null ? Collections.emptyMap() : result.getConfirmationPayload()));
            return new ToolCallOutcome(result, true);
        }
        toolCallMapper.updateById(row);
        String eventType = AgentResultStatus.isSuccess(result.getStatus()) ? "tool.call.completed" : "tool.call.failed";
        if (!descriptor.isInternal()) {
            eventPublisher.publish(context.getTurn().getId(), eventType, Map.of(
                    "toolCallId", row.getId(), "callId", row.getCallId(), "toolName", name,
                    "displayName", descriptor.getDisplayName(), "status", result.getStatus(),
                    "summary", result.getMessage(), "data", result.getData()));
        }
        return new ToolCallOutcome(result, false);
    }

    private AgentToolCall saveWaitingCall(AgentTurnContext context, ModelToolCall call, int step,
                                          ToolDescriptor descriptor, Map<String, Object> args) {
        AgentToolCall row = new AgentToolCall();
        row.setChatId(context.getChat().getId()); row.setTurnId(context.getTurn().getId()); row.setStepNo(step);
        row.setCallId(call.getId() == null ? "call_" + java.util.UUID.randomUUID() : call.getId());
        row.setToolName(call.getName()); row.setArgumentJson(toJson(args)); row.setArgumentDigest(digest(canonical(args)));
        row.setDedupeKey(digest(context.getTurn().getId() + "|" + call.getName() + "|" + canonical(args)));
        row.setIdempotencyKey(digest(context.getActor().getUserId() + ":" + context.getTurn().getClientRequestId() + ":" + call.getName() + ":" + canonical(args)));
        row.setStatus("WAITING_CONFIRMATION"); row.setDisplayName(descriptor.getDisplayName());
        row.setRequiresConfirmation(1); row.setConfirmationToken(java.util.UUID.randomUUID().toString()); row.setConfirmationStatus("PENDING");
        row.setStartedAt(new Date()); toolCallMapper.insert(row); return row;
    }

    private ToolResult runWithTimeout(AgentTool tool, ToolContext context, Map<String, Object> args, int timeoutMs) throws Exception {
        java.util.concurrent.CompletableFuture<ToolResult> future = java.util.concurrent.CompletableFuture.supplyAsync(
                () -> {
                    try { return tool.execute(context, args); }
                    catch (Exception e) { throw new java.util.concurrent.CompletionException(e); }
                }, agentExecutor);
        try {
            return future.get(Math.max(1000, timeoutMs), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            future.cancel(true);
            throw e;
        } catch (java.util.concurrent.ExecutionException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Exception) throw (Exception) cause;
            throw new IllegalStateException(cause);
        }
    }

    private Map<String, Object> assistantToolCallMessage(ModelResponse response) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "assistant"); message.put("content", response.getContent() == null ? "" : response.getContent());
        List<Map<String, Object>> calls = new ArrayList<>();
        for (ModelToolCall call : response.getToolCalls()) {
            Map<String, Object> function = new LinkedHashMap<>();
            function.put("name", call.getName()); function.put("arguments", call.getArguments());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", call.getId()); item.put("type", "function"); item.put("function", function);
            calls.add(item);
        }
        message.put("tool_calls", calls); return message;
    }

    private Map<String, Object> toolMessage(String callId, ToolResult result) {
        return Map.of("role", "tool", "tool_call_id", callId == null ? "" : callId,
                "content", trim(toJson(result), 16000));
    }

    private void emitAnswer(Long turnId, String text) {
        int size = 100;
        for (int start = 0; start < text.length(); start += size) {
            eventPublisher.publish(turnId, "assistant.delta", Map.of("delta", text.substring(start, Math.min(text.length(), start + size))));
        }
        eventPublisher.publish(turnId, "assistant.final", Map.of("content", text));
    }

    private void writeFallbackFollowups(AgentTurnContext context, List<AgentTool> tools) {
        AgentTool tool = registry.find("set_followups");
        if (tool == null) return;
        List<String> items = context.getLastBatchSummary() == null || context.getLastBatchSummary().isBlank()
                ? List.of("还能按什么条件筛选？", "帮我总结一下当前会话")
                : List.of("第二名为什么更适合？", "还有构图相近的作品吗？");
        ToolContext toolContext = ToolContext.builder().actor(context.getActor()).chat(context.getChat())
                .turn(context.getTurn()).attachments(context.getAttachments()).objectMapper(objectMapper).reporter(reporter).build();
        try { tool.execute(toolContext, Map.of("items", items)); }
        catch (Exception e) { log.debug("兜底追问写入失败: {}", e.getMessage()); }
    }

    private boolean isCancelled(Long turnId) {
        AgentTurn latest = turnMapper.selectById(turnId);
        return latest != null && AgentTurnStatus.CANCELLED.equals(latest.getStatus());
    }

    private void fail(AgentTurnContext context, String code, String message) {
        AgentTurn turn = context.getTurn();
        turn.setStatus(AgentTurnStatus.FAILED); turn.setErrorCode(code); turn.setErrorMessage(trim(message, 1000));
        turn.setFinishedAt(new Date()); turnMapper.updateById(turn);
        eventPublisher.publish(turn.getId(), "turn.failed", Map.of("code", code, "message", message));
        eventPublisher.complete(turn.getId());
    }

    private Map<String, Object> parseArgs(String json) {
        try { return objectMapper.readValue(json == null || json.isBlank() ? "{}" : json, Map.class); }
        catch (Exception e) { return new LinkedHashMap<>(); }
    }

    private String canonical(Object value) { return toJson(value); }
    private String toJson(Object value) {
        try { return objectMapper.writeValueAsString(value); } catch (Exception e) { return String.valueOf(value); }
    }
    private Map<String, Object> safeArgs(Map<String, Object> args) {
        Map<String, Object> copy = new LinkedHashMap<>(args == null ? Collections.emptyMap() : args);
        copy.remove("confirmed"); return copy;
    }
    private String trim(String value, int max) { return value == null || value.length() <= max ? value : value.substring(0, max); }
    private String digest(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(); for (byte b : hash) builder.append(String.format("%02x", b & 0xff));
            return builder.toString();
        } catch (Exception e) { return Integer.toHexString(value.hashCode()); }
    }

    private static class ToolCallOutcome {
        private final ToolResult result; private final boolean waitingConfirmation;
        private ToolCallOutcome(ToolResult result, boolean waitingConfirmation) { this.result = result; this.waitingConfirmation = waitingConfirmation; }
    }
}
