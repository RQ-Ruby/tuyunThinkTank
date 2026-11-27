package com.RQ.tuyunthinktank.agent.application.service;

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
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.Date;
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
        if (call == null) throw new IllegalArgumentException("工具调用不存在");
        AgentTurn turn = chatService.getOwnedTurn(call.getTurnId(), userId);
        AgentChat chat = chatService.getOwnedChat(turn.getChatId(), userId);
        if (!"WAITING_CONFIRMATION".equals(call.getStatus())) throw new IllegalArgumentException("该操作不需要确认或已处理");
        if (call.getConfirmationToken() == null || !call.getConfirmationToken().equals(token)) {
            throw new IllegalArgumentException("确认凭证无效");
        }
        long ttlMs = Math.max(30L, properties.getAgent().getConfirmationTtlSeconds()) * 1000L;
        if (call.getStartedAt() != null && System.currentTimeMillis() - call.getStartedAt().getTime() > ttlMs) {
            call.setStatus("CANCELLED"); call.setConfirmationStatus("EXPIRED"); toolCallMapper.updateById(call);
            throw new IllegalArgumentException("确认请求已过期，请重新发起");
        }
        if (!confirmed) {
            call.setStatus("CANCELLED"); call.setConfirmationStatus("REJECTED"); call.setConfirmedBy(userId);
            call.setConfirmedAt(new Date()); toolCallMapper.updateById(call);
            turn.setStatus(AgentTurnStatus.CANCELLED); turn.setFinishedAt(new Date());
            chatService.markTurn(turn, AgentTurnStatus.CANCELLED);
            eventPublisher.publish(turn.getId(), "turn.cancelled", Map.of("message", "用户取消了写操作"));
            eventPublisher.complete(turn.getId());
            return;
        }
        User user = userService.getById(userId);
        if (user == null) throw new IllegalArgumentException("用户不存在");
        AgentTool tool = registry.find(call.getToolName());
        if (tool == null || !registry.isEnabled(call.getToolName())) throw new IllegalArgumentException("工具已停用或不存在");
        if (!tool.descriptor().roles().isEmpty()
                && !tool.descriptor().roles().contains("admin".equals(user.getUserRole()) ? "ADMIN" : "USER")) {
            throw new IllegalArgumentException("当前账号没有该工具权限");
        }
        AgentActor actor = AgentActor.builder().userId(userId).user(user).admin("admin".equals(user.getUserRole())).build();
        call.setStatus("RUNNING"); call.setConfirmationStatus("CONFIRMED"); call.setConfirmedBy(userId);
        call.setConfirmedAt(new Date()); toolCallMapper.updateById(call);
        ToolResult result;
        try {
            Map<String, Object> args = objectMapper.readValue(call.getArgumentJson(), Map.class);
            args.put("confirmed", true);
            ToolContext context = ToolContext.builder().actor(actor).chat(chat).turn(turn).toolCall(call)
                    .objectMapper(objectMapper).reporter(reporter).build();
            result = tool.execute(context, args);
        } catch (Exception e) {
            result = ToolResult.failed("确认后执行失败：" + (e.getMessage() == null ? "未知错误" : e.getMessage()), "CONFIRM_EXEC_FAILED", true);
        }
        call.setStatus("SUCCEEDED".equals(result.getStatus()) || "WARNING".equals(result.getStatus()) ? "SUCCEEDED" : "FAILED");
        call.setResultJson(toJson(result)); call.setSummary(limit(result.getMessage(), 512)); call.setFinishedAt(new Date());
        call.setErrorCode(result.getErrorCode()); call.setErrorMessage("SUCCEEDED".equals(call.getStatus()) ? null : limit(result.getMessage(), 1024));
        toolCallMapper.updateById(call);
        eventPublisher.publish(turn.getId(), "SUCCEEDED".equals(call.getStatus()) ? "tool.call.completed" : "tool.call.failed",
                Map.of("toolCallId", call.getId(), "toolName", call.getToolName(), "status", result.getStatus(),
                        "summary", result.getMessage(), "data", result.getData()));
        chatService.persistAssistant(chat.getId(), turn.getId(), result.getMessage());
        turn.setStatus("SUCCEEDED".equals(call.getStatus()) ? AgentTurnStatus.SUCCEEDED : AgentTurnStatus.FAILED);
        turn.setFinishedAt(new Date()); chatService.markTurn(turn, turn.getStatus());
        eventPublisher.publish(turn.getId(), turn.getStatus().equals(AgentTurnStatus.SUCCEEDED) ? "turn.completed" : "turn.failed",
                Map.of("message", result.getMessage()));
        eventPublisher.complete(turn.getId());
    }

    private String limit(String value, int max) {
        return value == null || value.length() <= max ? value : value.substring(0, max);
    }

    private String toJson(Object value) {
        try { return objectMapper.writeValueAsString(value); }
        catch (Exception e) { return "{}"; }
    }
}