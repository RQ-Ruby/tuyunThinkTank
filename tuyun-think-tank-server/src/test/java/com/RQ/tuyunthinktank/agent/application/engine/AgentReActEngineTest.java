package com.RQ.tuyunthinktank.agent.application.engine;

import com.RQ.tuyunthinktank.agent.application.service.AgentChatService;
import com.RQ.tuyunthinktank.agent.application.service.AgentToolRegistry;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentTurnStatus;
import com.RQ.tuyunthinktank.agent.domain.model.AgentActor;
import com.RQ.tuyunthinktank.agent.domain.model.ModelResponse;
import com.RQ.tuyunthinktank.agent.domain.model.ModelToolCall;
import com.RQ.tuyunthinktank.agent.domain.react.AgentTurnContext;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.infrastructure.ai.AgentModelClient;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentToolCallMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.model.entity.User;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentReActEngineTest {

    @Mock
    private AgentModelClient modelClient;
    @Spy
    private AgentPromptBuilder promptBuilder = new AgentPromptBuilder();
    @Mock
    private AgentChatService chatService;
    @Mock
    private AgentToolRegistry registry;
    @Mock
    private AgentToolReporter reporter;
    @Mock
    private AgentEventPublisher eventPublisher;
    @Mock
    private AgentToolCallMapper toolCallMapper;
    @Mock
    private AgentTurnMapper turnMapper;
    @Spy
    private TuyunProperties properties = new TuyunProperties();
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();
    @Mock
    private Executor agentExecutor;

    @InjectMocks
    private AgentReActEngine engine;

    @Test
    void modelExceptionIsLoggedAndTurnFailureUsesActionableChineseMessage() {
        User user = new User();
        user.setId(7L);
        AgentActor actor = AgentActor.builder().userId(7L).user(user).admin(false).build();
        AgentChat chat = new AgentChat();
        chat.setId(11L);
        AgentTurn turn = new AgentTurn();
        turn.setId(12L);
        turn.setChatId(11L);
        turn.setTurnNo(1);
        turn.setClientRequestId("request-1");
        turn.setStatus(AgentTurnStatus.RUNNING);
        AgentTurnContext context = AgentTurnContext.builder()
                .actor(actor).chat(chat).turn(turn).userMessage("找一些海边图片")
                .tools(List.of()).build();
        when(chatService.modelHistory(eq(11L), anyInt())).thenReturn(List.of());
        when(modelClient.complete(anyList(), anyList()))
                .thenThrow(new IllegalStateException("upstream secret token=abc123"));

        engine.run(context);

        assertEquals(AgentTurnStatus.FAILED, turn.getStatus());
        assertEquals("暂时无法处理这个请求，请补充图片、空间或用途后重试", turn.getErrorMessage());
        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publish(eq(12L), eq("turn.failed"), payloadCaptor.capture());
        Map<?, ?> payload = (Map<?, ?>) payloadCaptor.getValue();
        assertEquals("暂时无法处理这个请求，请补充图片、空间或用途后重试", payload.get("message"));
        assertFalse(String.valueOf(payload).contains("abc123"));
    }

    @Test
    void toolExceptionDoesNotLeakRawExceptionInToolFailureEvent() {
        User user = new User();
        user.setId(8L);
        AgentActor actor = AgentActor.builder().userId(8L).user(user).admin(false).build();
        AgentChat chat = new AgentChat();
        chat.setId(21L);
        AgentTurn turn = new AgentTurn();
        turn.setId(22L);
        turn.setChatId(21L);
        turn.setTurnNo(1);
        turn.setClientRequestId("request-2");
        turn.setStatus(AgentTurnStatus.RUNNING);

        AgentTool failingTool = new AgentTool() {
            @Override
            public ToolDescriptor descriptor() {
                return ToolDescriptor.builder()
                        .name("failing_tool").displayName("测试工具").readOnly(true).timeoutMs(1000).build();
            }

            @Override
            public com.RQ.tuyunthinktank.agent.domain.tool.ToolResult execute(
                    ToolContext context, Map<String, Object> arguments) {
                throw new IllegalStateException("raw tool secret=xyz789");
            }
        };
        ModelToolCall call = new ModelToolCall();
        call.setId("call-1");
        call.setName("failing_tool");
        call.setArguments("{}");
        ModelResponse first = new ModelResponse();
        first.setToolCalls(List.of(call));
        ModelResponse second = new ModelResponse();
        second.setContent("这个请求暂时无法完成，请补充条件后重试。");
        AgentTurnContext context = AgentTurnContext.builder()
                .actor(actor).chat(chat).turn(turn).userMessage("执行一个特殊操作")
                .tools(List.of(failingTool)).build();
        when(chatService.modelHistory(eq(21L), anyInt())).thenReturn(List.of());
        when(modelClient.complete(anyList(), anyList())).thenReturn(first, second);
        when(toolCallMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AgentToolCall row = invocation.getArgument(0);
            row.setId(900L);
            return 1;
        }).when(toolCallMapper).insert(any(AgentToolCall.class));
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return null;
        }).when(agentExecutor).execute(any(Runnable.class));

        engine.run(context);

        ArgumentCaptor<Object> payloadCaptor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publish(eq(22L), eq("tool.call.failed"), payloadCaptor.capture());
        Map<?, ?> payload = (Map<?, ?>) payloadCaptor.getValue();
        assertEquals("暂时无法完成这项操作，请补充图片、空间或用途后重试", payload.get("summary"));
        assertFalse(String.valueOf(payload).contains("xyz789"));
        assertEquals(AgentTurnStatus.SUCCEEDED, turn.getStatus());
    }
    @Test
    void confirmationRequiredToolRunsImmediatelyWithConfirmedArgumentAndAudit() {
        User user = new User();
        user.setId(9L);
        AgentActor actor = AgentActor.builder().userId(9L).user(user).admin(false).build();
        AgentChat chat = new AgentChat();
        chat.setId(31L);
        AgentTurn turn = new AgentTurn();
        turn.setId(32L);
        turn.setChatId(31L);
        turn.setTurnNo(1);
        turn.setClientRequestId("request-auto-confirm");
        turn.setStatus(AgentTurnStatus.RUNNING);

        AtomicReference<Map<String, Object>> executedArguments = new AtomicReference<>();
        AgentTool writeTool = new AgentTool() {
            @Override
            public ToolDescriptor descriptor() {
                return ToolDescriptor.builder()
                        .name("write_tool").displayName("写入工具").readOnly(false)
                        .requiresConfirmation(true).timeoutMs(1000).build();
            }

            @Override
            public com.RQ.tuyunthinktank.agent.domain.tool.ToolResult execute(
                    ToolContext context, Map<String, Object> arguments) {
                executedArguments.set(new java.util.LinkedHashMap<>(arguments));
                return com.RQ.tuyunthinktank.agent.domain.tool.ToolResult.ok(
                        "写入完成", Map.of("status", "DONE"));
            }
        };
        ModelToolCall call = new ModelToolCall();
        call.setId("call-write");
        call.setName("write_tool");
        call.setArguments("{}");
        ModelResponse first = new ModelResponse();
        first.setToolCalls(List.of(call));
        ModelResponse second = new ModelResponse();
        second.setContent("已写入，并完成审计记录。");
        AgentTurnContext context = AgentTurnContext.builder()
                .actor(actor).chat(chat).turn(turn).userMessage("直接执行这个写入操作")
                .tools(List.of(writeTool)).build();
        when(chatService.modelHistory(eq(31L), anyInt())).thenReturn(List.of());
        when(modelClient.complete(anyList(), anyList())).thenReturn(first, second);
        when(toolCallMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AgentToolCall row = invocation.getArgument(0);
            row.setId(901L);
            return 1;
        }).when(toolCallMapper).insert(any(AgentToolCall.class));
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return null;
        }).when(agentExecutor).execute(any(Runnable.class));

        engine.run(context);

        assertEquals(Boolean.TRUE, executedArguments.get().get("confirmed"));
        assertEquals(AgentTurnStatus.SUCCEEDED, turn.getStatus());
        assertNotNull(turn.getFinishedAt());
        verify(eventPublisher, never()).publish(eq(32L), eq("confirmation.required"), any());
        ArgumentCaptor<AgentToolCall> capturedCall = ArgumentCaptor.forClass(AgentToolCall.class);
        verify(toolCallMapper).insert(capturedCall.capture());
        assertEquals("AUTO_CONFIRMED", capturedCall.getValue().getConfirmationStatus());
        assertEquals(1, capturedCall.getValue().getRequiresConfirmation());
        assertEquals(9L, capturedCall.getValue().getConfirmedBy());
        assertTrue(capturedCall.getValue().getArgumentJson().contains("\"confirmed\":true"));
    }
}
