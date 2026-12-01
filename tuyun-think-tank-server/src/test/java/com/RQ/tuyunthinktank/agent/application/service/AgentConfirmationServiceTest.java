package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.domain.enums.AgentResultStatus;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentToolCallStatus;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentTurnStatus;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentToolCallMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.UserService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AgentConfirmationServiceTest {

    @Mock private AgentChatService chatService;
    @Mock private AgentToolRegistry registry;
    @Mock private AgentToolCallMapper toolCallMapper;
    @Mock private AgentEventPublisher eventPublisher;
    @Mock private AgentToolReporter reporter;
    @Mock private ObjectMapper objectMapper;
    @Mock private UserService userService;
    @Mock private TuyunProperties properties;
    @Mock private TuyunProperties.Agent agentProperties;
    @Mock private AgentTool tool;

    @InjectMocks private AgentConfirmationService service;

    private AgentChat chat;
    private AgentTurn turn;
    private AgentToolCall call;
    private User user;

    @BeforeEach
    void setUp() throws Exception {
        chat = new AgentChat();
        chat.setId(8L);
        chat.setUserId(1L);

        turn = new AgentTurn();
        turn.setId(7L);
        turn.setChatId(8L);
        turn.setStatus(AgentTurnStatus.WAITING_CONFIRMATION);

        call = new AgentToolCall();
        call.setId(10L);
        call.setTurnId(7L);
        call.setCallId("call-10");
        call.setToolName("edit_metadata");
        call.setDisplayName("编辑图片资料");
        call.setStatus(AgentToolCallStatus.WAITING_CONFIRMATION);
        call.setConfirmationToken("token");
        call.setArgumentJson("{\"pictureId\":101}");
        call.setStartedAt(new Date());

        user = new User();
        user.setId(1L);
        user.setUserRole("user");

        when(toolCallMapper.selectById(10L)).thenReturn(call);
        when(chatService.getOwnedTurn(7L, 1L)).thenReturn(turn);
        when(chatService.getOwnedChat(8L, 1L)).thenReturn(chat);
        when(userService.getById(1L)).thenReturn(user);
        when(registry.find("edit_metadata")).thenReturn(tool);
        when(registry.isEnabled("edit_metadata")).thenReturn(true);
        when(tool.descriptor()).thenReturn(ToolDescriptor.builder()
                .name("edit_metadata").displayName("编辑图片资料").build());
        when(properties.getAgent()).thenReturn(agentProperties);
        when(agentProperties.getConfirmationTtlSeconds()).thenReturn(600);
        when(objectMapper.readValue(anyString(), eq(Map.class))).thenReturn(new LinkedHashMap<>());
        when(objectMapper.writeValueAsString(any())).thenReturn("{}");
    }

    @Test
    void treatsOkAsSuccessfulConfirmation() throws Exception {
        when(tool.execute(any(ToolContext.class), anyMap()))
                .thenReturn(ToolResult.ok("图片资料已保存", Map.of("pictureId", 101)));

        service.confirm(10L, 1L, "token", true);

        assertEquals(AgentToolCallStatus.SUCCEEDED, call.getStatus());
        assertEquals(AgentTurnStatus.SUCCEEDED, turn.getStatus());
        assertNull(call.getErrorMessage());
        verify(chatService).persistAssistant(8L, 7L, "图片资料已保存");
        verify(eventPublisher).publish(eq(7L), eq("tool.call.started"), anyMap());
        verify(eventPublisher).publish(eq(7L), eq("tool.call.completed"), anyMap());
        verify(eventPublisher).publish(eq(7L), eq("turn.completed"), anyMap());
        verify(eventPublisher).complete(7L);
    }

    @Test
    void treatsWarningAsSuccessfulConfirmation() throws Exception {
        when(tool.execute(any(ToolContext.class), anyMap()))
                .thenReturn(ToolResult.builder().status(AgentResultStatus.WARNING)
                        .message("操作完成但存在提示").data(Map.of()).build());

        service.confirm(10L, 1L, "token", true);

        assertEquals(AgentToolCallStatus.SUCCEEDED, call.getStatus());
        assertEquals(AgentTurnStatus.SUCCEEDED, turn.getStatus());
        verify(eventPublisher).publish(eq(7L), eq("tool.call.completed"), anyMap());
    }

    @Test
    void rejectsAndDoesNotExecuteAfterTurnWasCancelled() throws Exception {
        turn.setStatus(AgentTurnStatus.CANCELLED);
        call.setStatus(AgentToolCallStatus.CANCELLED);

        assertThrows(BusinessException.class,
                () -> service.confirm(10L, 1L, "token", true));

        verify(tool, never()).execute(any(ToolContext.class), anyMap());
        assertEquals(AgentToolCallStatus.CANCELLED, call.getStatus());
        verify(eventPublisher).complete(7L);
    }

    @Test
    void expiresConfirmationAndEndsTurn() throws Exception {
        call.setStartedAt(new Date(System.currentTimeMillis() - 601_000L));

        assertThrows(BusinessException.class,
                () -> service.confirm(10L, 1L, "token", true));

        assertEquals(AgentToolCallStatus.CANCELLED, call.getStatus());
        assertEquals("EXPIRED", call.getConfirmationStatus());
        assertEquals(AgentTurnStatus.CANCELLED, turn.getStatus());
        verify(tool, never()).execute(any(ToolContext.class), anyMap());
        verify(eventPublisher).publish(eq(7L), eq("turn.cancelled"), anyMap());
        verify(eventPublisher).complete(7L);
    }

    @Test
    void doesNotExecuteWhenTurnIsCancelledAfterConfirmationClaim() throws Exception {
        AgentTurn cancelledTurn = new AgentTurn();
        cancelledTurn.setId(7L);
        cancelledTurn.setChatId(8L);
        cancelledTurn.setStatus(AgentTurnStatus.CANCELLED);
        when(chatService.getOwnedTurn(7L, 1L)).thenReturn(turn, cancelledTurn);

        assertThrows(BusinessException.class,
                () -> service.confirm(10L, 1L, "token", true));

        verify(tool, never()).execute(any(ToolContext.class), anyMap());
        assertEquals(AgentToolCallStatus.CANCELLED, call.getStatus());
        verify(eventPublisher).complete(7L);
    }
}
