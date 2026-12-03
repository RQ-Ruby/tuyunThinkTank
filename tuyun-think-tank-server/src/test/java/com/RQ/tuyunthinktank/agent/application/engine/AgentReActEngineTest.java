package com.RQ.tuyunthinktank.agent.application.engine;

import com.RQ.tuyunthinktank.agent.application.service.AgentChatService;
import com.RQ.tuyunthinktank.agent.application.service.AgentTitleService;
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
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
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
import static org.mockito.Mockito.times;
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
    private AgentTitleService titleService;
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
    @Test
    void perToolBudgetDeniesExcessCallsAndLetsModelFinish() {
        User user = new User();
        user.setId(17L);
        AgentActor actor = AgentActor.builder().userId(17L).user(user).admin(false).build();
        AgentChat chat = new AgentChat();
        chat.setId(41L);
        AgentTurn turn = new AgentTurn();
        turn.setId(42L);
        turn.setChatId(41L);
        turn.setTurnNo(2);
        turn.setClientRequestId("request-tool-budget");
        turn.setStatus(AgentTurnStatus.RUNNING);

        AtomicInteger executions = new AtomicInteger();
        AgentTool limitedTool = new AgentTool() {
            @Override
            public ToolDescriptor descriptor() {
                return ToolDescriptor.builder().name("limited_tool").displayName("受限工具")
                        .readOnly(false).timeoutMs(1000).maxCallsPerTurn(1).build();
            }

            @Override
            public com.RQ.tuyunthinktank.agent.domain.tool.ToolResult execute(
                    ToolContext context, Map<String, Object> arguments) {
                executions.incrementAndGet();
                return com.RQ.tuyunthinktank.agent.domain.tool.ToolResult.ok("第一次执行成功", Map.of("ok", true));
            }
        };
        ModelToolCall firstCall = new ModelToolCall();
        firstCall.setId("call-limited-1");
        firstCall.setName("limited_tool");
        firstCall.setArguments("{\"n\":1}");
        ModelToolCall secondCall = new ModelToolCall();
        secondCall.setId("call-limited-2");
        secondCall.setName("limited_tool");
        secondCall.setArguments("{\"n\":2}");
        ModelResponse first = new ModelResponse();
        first.setToolCalls(List.of(firstCall, secondCall));
        ModelResponse second = new ModelResponse();
        second.setContent("已使用一次受限工具，并完成回答。");

        AgentTurnContext context = AgentTurnContext.builder()
                .actor(actor).chat(chat).turn(turn).userMessage("执行受限操作")
                .tools(List.of(limitedTool)).build();
        when(chatService.modelHistory(eq(41L), anyInt())).thenReturn(List.of());
        when(modelClient.complete(anyList(), anyList())).thenReturn(first, second);
        when(toolCallMapper.selectOne(any())).thenReturn(null);
        doAnswer(invocation -> {
            AgentToolCall row = invocation.getArgument(0);
            row.setId(910L);
            return 1;
        }).when(toolCallMapper).insert(any(AgentToolCall.class));
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return null;
        }).when(agentExecutor).execute(any(Runnable.class));

        engine.run(context);

        assertEquals(1, executions.get());
        assertEquals(AgentTurnStatus.SUCCEEDED, turn.getStatus());
        ArgumentCaptor<List> messageLists = ArgumentCaptor.forClass(List.class);
        verify(modelClient, times(2)).complete(messageLists.capture(), anyList());
        assertTrue(String.valueOf(messageLists.getAllValues().get(1)).contains("TOOL_CALL_LIMIT_EXCEEDED"));
    }

    @Test
    void globalToolBudgetDeniesExtraCallsAndForcesFinalAnswerWithoutTools() {
        User user = new User();
        user.setId(18L);
        AgentActor actor = AgentActor.builder().userId(18L).user(user).admin(false).build();
        AgentChat chat = new AgentChat();
        chat.setId(51L);
        AgentTurn turn = new AgentTurn();
        turn.setId(52L);
        turn.setChatId(51L);
        turn.setTurnNo(2);
        turn.setClientRequestId("request-global-budget");
        turn.setStatus(AgentTurnStatus.RUNNING);

        AtomicInteger executions = new AtomicInteger();
        AgentTool unlimitedTool = new AgentTool() {
            @Override
            public ToolDescriptor descriptor() {
                return ToolDescriptor.builder().name("unlimited_tool").displayName("普通工具")
                        .readOnly(true).timeoutMs(1000).build();
            }

            @Override
            public com.RQ.tuyunthinktank.agent.domain.tool.ToolResult execute(
                    ToolContext context, Map<String, Object> arguments) {
                executions.incrementAndGet();
                return com.RQ.tuyunthinktank.agent.domain.tool.ToolResult.ok("工具执行成功", Map.of("ok", true));
            }
        };
        List<ModelToolCall> calls = java.util.stream.IntStream.rangeClosed(1, 41)
                .mapToObj(index -> {
                    ModelToolCall call = new ModelToolCall();
                    call.setId("call-global-" + index);
                    call.setName("unlimited_tool");
                    call.setArguments("{\"n\":" + index + "}");
                    return call;
                }).toList();
        ModelResponse first = new ModelResponse();
        first.setToolCalls(calls);
        ModelResponse second = new ModelResponse();
        second.setContent("工具额度已用完，已根据已有结果完成回答。");

        AgentTurnContext context = AgentTurnContext.builder()
                .actor(actor).chat(chat).turn(turn).userMessage("连续执行工具")
                .tools(List.of(unlimitedTool)).build();
        when(chatService.modelHistory(eq(51L), anyInt())).thenReturn(List.of());
        when(modelClient.complete(anyList(), anyList())).thenReturn(first, second);
        when(toolCallMapper.selectOne(any())).thenReturn(null);
        AtomicLong ids = new AtomicLong(920L);
        doAnswer(invocation -> {
            AgentToolCall row = invocation.getArgument(0);
            row.setId(ids.getAndIncrement());
            return 1;
        }).when(toolCallMapper).insert(any(AgentToolCall.class));
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return null;
        }).when(agentExecutor).execute(any(Runnable.class));

        engine.run(context);

        assertEquals(40, executions.get());
        assertEquals(40, turn.getStepCount());
        assertEquals(AgentTurnStatus.SUCCEEDED, turn.getStatus());
        ArgumentCaptor<List> toolsLists = ArgumentCaptor.forClass(List.class);
        verify(modelClient, times(2)).complete(anyList(), toolsLists.capture());
        assertTrue(toolsLists.getAllValues().get(1).isEmpty());
    }}
