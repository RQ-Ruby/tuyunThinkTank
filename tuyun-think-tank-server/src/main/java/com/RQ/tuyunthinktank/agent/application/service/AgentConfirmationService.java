package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.domain.enums.AgentResultStatus;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentToolCallStatus;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentTurnStatus;
import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentToolCallMapper;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

/** 写工具确认闭环：一次性 token、归属校验、确认后执行和终态事件。 */
@Service
public class AgentConfirmationService {
    @Resource private AgentChatService chatService;
    @Resource private AgentToolRegistry registry;
    @Resource private AgentToolCallMapper toolCallMapper;
    @Resource private AgentEventPublisher eventPublisher;
    @Resource private AgentToolReporter reporter;
    @Resource private ObjectMapper objectMapper;
    @Resource private UserService userService;
    @Resource private TuyunProperties properties;

    public void confirm(Long toolCallId, Long userId, String token, boolean confirmed) {
        AgentToolCall call = toolCallMapper.selectById(toolCallId);
        if (call == null) throw new BusinessException(ErrorCode.OPERATION_ERROR, "工具调用不存在");
        AgentTurn turn = chatService.getOwnedTurn(call.getTurnId(), userId);
        AgentChat chat = chatService.getOwnedChat(turn.getChatId(), userId);

        if (AgentTurnStatus.CANCELLED.equals(turn.getStatus())) {
            cancelCall(call, userId, "CANCELLED", "本轮对话已取消，操作未执行");
            eventPublisher.complete(turn.getId());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "本轮对话已取消，操作未执行");
        }
        if (AgentTurnStatus.SUCCEEDED.equals(turn.getStatus())
                || AgentTurnStatus.FAILED.equals(turn.getStatus())) {
            cancelCall(call, userId, "STALE", "轮次已经结束，操作未执行");
            eventPublisher.complete(turn.getId());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "轮次已经结束，操作未执行");
        }
        if (!AgentTurnStatus.WAITING_CONFIRMATION.equals(turn.getStatus())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "轮次当前状态不允许确认");
        }
        if (!AgentToolCallStatus.WAITING_CONFIRMATION.equals(call.getStatus())) {
            if (AgentToolCallStatus.CANCELLED.equals(call.getStatus())) {
                cancelTurn(turn, call, userId, "CONFIRMATION_CANCELLED", "待确认操作已取消");
            }
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "该操作不需要确认或已处理");
        }
        if (call.getConfirmationToken() == null || !call.getConfirmationToken().equals(token)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "确认凭证无效");
        }
        long ttlMs = Math.max(30L, properties.getAgent().getConfirmationTtlSeconds()) * 1000L;
        if (call.getStartedAt() != null && System.currentTimeMillis() - call.getStartedAt().getTime() > ttlMs) {
            cancelTurn(turn, call, userId, "CONFIRMATION_EXPIRED", "确认请求已过期，请重新发起");
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "确认请求已过期，请重新发起");
        }
        if (!confirmed) {
            cancelTurn(turn, call, userId, "CONFIRMATION_REJECTED", "用户取消了写操作");
            return;
        }

        User user = userService.getById(userId);
        if (user == null) throw new BusinessException(ErrorCode.OPERATION_ERROR, "用户不存在");
        AgentTool tool = registry.find(call.getToolName());
        if (tool == null || !registry.isEnabled(call.getToolName())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "工具已停用或不存在");
        }
        if (!tool.descriptor().roles().isEmpty()
                && !tool.descriptor().roles().contains("admin".equals(user.getUserRole()) ? "ADMIN" : "USER")) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "当前账号没有该工具权限");
        }

        // 再次读取数据库状态，避免取消请求在这个检查窗口内已经完成
        AgentTurn latestTurn = chatService.getOwnedTurn(turn.getId(), userId);
        if (latestTurn == null || AgentTurnStatus.CANCELLED.equals(latestTurn.getStatus())) {
            cancelCall(call, userId, "CANCELLED", "本轮对话已取消，操作未执行");
            eventPublisher.complete(turn.getId());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "本轮对话已取消，操作未执行");
        }
        if (!AgentTurnStatus.WAITING_CONFIRMATION.equals(latestTurn.getStatus())) {
            cancelCall(call, userId, "STALE", "轮次已经结束，操作未执行");
            eventPublisher.complete(turn.getId());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "轮次已经结束，操作未执行");
        }

        Date runningAt = new Date();
        call.setStatus(AgentToolCallStatus.RUNNING);
        call.setConfirmationStatus("CONFIRMED");
        call.setConfirmedBy(userId);
        call.setConfirmedAt(runningAt);
        call.setSummary("正在执行已确认的操作");
        toolCallMapper.updateById(call);
        turn.setStatus(AgentTurnStatus.RUNNING);
        chatService.markTurn(turn, AgentTurnStatus.RUNNING);
        publishToolStarted(turn, call);

        AgentActor actor = AgentActor.builder().userId(userId).user(user)
                .admin("admin".equals(user.getUserRole())).build();
        ToolResult result;
        try {
            Map<String, Object> args;
            if (call.getArgumentJson() == null || call.getArgumentJson().isBlank()) {
                args = new LinkedHashMap<>();
            } else {
                args = objectMapper.readValue(call.getArgumentJson(), Map.class);
            }
            args = args == null ? new LinkedHashMap<>() : new LinkedHashMap<>(args);
            args.put("confirmed", true);
            ToolContext context = ToolContext.builder().actor(actor).chat(chat).turn(turn).toolCall(call)
                    .objectMapper(objectMapper).reporter(reporter).build();
            result = tool.execute(context, args);
            if (result == null) {
                result = ToolResult.failed("工具没有返回执行结果", "EMPTY_TOOL_RESULT", false);
            }
        } catch (Exception e) {
            String detail = e instanceof BusinessException && e.getMessage() != null && !e.getMessage().isBlank()
                    ? e.getMessage() : "请检查操作对象和参数后重试";
            result = ToolResult.failed(detail, "CONFIRM_EXEC_FAILED", true);
        }

        boolean success = AgentResultStatus.isSuccess(result.getStatus());
        String message = result.getMessage() == null || result.getMessage().isBlank()
                ? (success ? "操作已完成" : "操作执行失败") : result.getMessage();
        call.setStatus(success ? AgentToolCallStatus.SUCCEEDED : AgentToolCallStatus.FAILED);
        call.setResultJson(toJson(result));
        call.setSummary(limit(message, 512));
        call.setErrorCode(success ? null : (result.getErrorCode() == null ? "CONFIRM_EXEC_FAILED" : result.getErrorCode()));
        call.setErrorMessage(success ? null : limit(message, 1024));
        call.setBusinessResultId(result.getBusinessResultId());
        call.setFinishedAt(new Date());
        toolCallMapper.updateById(call);

        publishToolResult(turn, call, result, success);
        chatService.persistAssistant(chat.getId(), turn.getId(), message);
        emitAssistant(turn.getId(), message);
        turn.setStatus(success ? AgentTurnStatus.SUCCEEDED : AgentTurnStatus.FAILED);
        turn.setErrorCode(success ? null : call.getErrorCode());
        turn.setErrorMessage(success ? null : limit(message, 1000));
        chatService.markTurn(turn, turn.getStatus());
        Map<String, Object> turnPayload = new LinkedHashMap<>();
        turnPayload.put("turnId", turn.getId());
        turnPayload.put("status", turn.getStatus());
        turnPayload.put("toolCallId", call.getId());
        if (!success) turnPayload.put("message", message);
        eventPublisher.publish(turn.getId(), success ? "turn.completed" : "turn.failed", turnPayload);
        eventPublisher.complete(turn.getId());
    }

    private void publishToolStarted(AgentTurn turn, AgentToolCall call) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("toolCallId", call.getId());
        payload.put("callId", call.getCallId());
        payload.put("toolName", call.getToolName());
        payload.put("displayName", call.getDisplayName());
        eventPublisher.publish(turn.getId(), "tool.call.started", payload);
    }

    private void publishToolResult(AgentTurn turn, AgentToolCall call, ToolResult result, boolean success) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("toolCallId", call.getId());
        payload.put("callId", call.getCallId());
        payload.put("toolName", call.getToolName());
        payload.put("displayName", call.getDisplayName());
        payload.put("status", result.getStatus());
        payload.put("summary", call.getSummary());
        payload.put("data", result.getData() == null ? Map.of() : result.getData());
        eventPublisher.publish(turn.getId(), success ? "tool.call.completed" : "tool.call.failed", payload);
    }

    private void cancelTurn(AgentTurn turn, AgentToolCall call, Long userId, String code, String message) {
        cancelCall(call, userId, code.equals("CONFIRMATION_EXPIRED")
                ? "EXPIRED" : "REJECTED", message);
        if (turn != null && !AgentTurnStatus.CANCELLED.equals(turn.getStatus())) {
            AgentChat chat = chatService.getOwnedChat(turn.getChatId(), userId);
            chatService.persistAssistant(chat.getId(), turn.getId(), message);
            turn.setStatus(AgentTurnStatus.CANCELLED);
            turn.setErrorCode(code);
            turn.setErrorMessage(limit(message, 1000));
            chatService.markTurn(turn, AgentTurnStatus.CANCELLED);
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("message", message);
            payload.put("code", code);
            eventPublisher.publish(turn.getId(), "assistant.final", Map.of("content", message));
            eventPublisher.publish(turn.getId(), "turn.cancelled", payload);
        }
        if (turn != null) eventPublisher.complete(turn.getId());
    }

    private void cancelCall(AgentToolCall call, Long userId, String confirmationStatus, String message) {
        if (call == null || (!AgentToolCallStatus.WAITING_CONFIRMATION.equals(call.getStatus())
                && !AgentToolCallStatus.RUNNING.equals(call.getStatus()))) return;
        call.setStatus(AgentToolCallStatus.CANCELLED);
        call.setConfirmationStatus(confirmationStatus);
        call.setConfirmedBy(userId);
        call.setConfirmedAt(new Date());
        call.setSummary(limit(message, 512));
        call.setFinishedAt(new Date());
        toolCallMapper.updateById(call);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("toolCallId", call.getId());
        payload.put("callId", call.getCallId());
        payload.put("toolName", call.getToolName());
        payload.put("displayName", call.getDisplayName());
        payload.put("status", AgentToolCallStatus.CANCELLED);
        payload.put("summary", message);
        eventPublisher.publish(call.getTurnId(), "tool.call.cancelled", payload);
    }

    private void emitAssistant(Long turnId, String message) {
        int size = 100;
        for (int start = 0; start < message.length(); start += size) {
            eventPublisher.publish(turnId, "assistant.delta",
                    Map.of("delta", message.substring(start, Math.min(message.length(), start + size))));
        }
        eventPublisher.publish(turnId, "assistant.final", Map.of("content", message));
    }

    private String limit(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private String toJson(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (Exception e) { return "{}"; }
    }
}
