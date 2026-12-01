package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.api.dto.AgentTurnRequest;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentToolCallStatus;
import com.RQ.tuyunthinktank.agent.domain.enums.AgentTurnStatus;
import com.RQ.tuyunthinktank.agent.domain.react.AgentTurnContext;
import com.RQ.tuyunthinktank.agent.domain.react.ReActEngine;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentToolCall;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentTurn;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentToolCallMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AgentTurnServiceTest {

    @Mock private AgentChatService chatService;
    @Mock private AgentAttachmentService attachmentService;
    @Mock private AgentToolRegistry toolRegistry;
    @Mock private AgentCandidateService candidateService;
    @Mock private ReActEngine reActEngine;
    @Mock private AgentEventPublisher eventPublisher;
    @Mock private AgentConfirmationService confirmationService;
    @Mock private UserService userService;
    @Mock private TuyunProperties properties;
    @Mock private AgentTurnMapper turnMapper;
    @Mock private AgentToolCallMapper toolCallMapper;
    @Mock private AgentImageEditService imageEditService;
    @Mock private PictureService pictureService;
    @Mock private PicturePermissionService picturePermissionService;
    @Mock private Executor agentExecutor;

    @InjectMocks private AgentTurnService service;

    private User user;
    private AgentChat chat;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUserRole("user");
        chat = new AgentChat();
        chat.setId(2L);
        chat.setUserId(1L);
        when(chatService.getOwnedChat(2L, 1L)).thenReturn(chat);
        when(attachmentService.getOwned(anyList(), eq(1L))).thenReturn(List.of());
        when(toolRegistry.enabledTools(any())).thenReturn(List.of());
        when(candidateService.activeSelections(2L)).thenReturn(List.of());
        when(candidateService.lastBatchSummary(2L)).thenReturn(null);
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return null;
        }).when(agentExecutor).execute(any(Runnable.class));
    }

    @Test
    void passesPictureIdIntoReActContextAfterPermissionCheck() {
        Picture picture = new Picture();
        picture.setId(55L);
        when(pictureService.getPictureByIdWithCache(55L)).thenReturn(picture);
        AgentTurn turn = new AgentTurn();
        turn.setId(7L);
        turn.setChatId(2L);
        turn.setTurnNo(1);
        turn.setStatus(AgentTurnStatus.QUEUED);
        when(chatService.createTurn(eq(2L), eq(1L), eq("req-1"), eq(null), eq("查看这张图")))
                .thenReturn(turn);

        AgentTurnRequest request = new AgentTurnRequest();
        request.setMessage("查看这张图");
        request.setClientRequestId("req-1");
        request.setPictureId(55L);

        service.start(2L, request, user);

        verify(picturePermissionService).assertCanView(picture, user);
        ArgumentCaptor<AgentTurnContext> captor = ArgumentCaptor.forClass(AgentTurnContext.class);
        verify(reActEngine).run(captor.capture());
        assertEquals(55L, captor.getValue().getPictureId());
    }

    @Test
    void rejectsPictureBeforeCreatingTurnWhenPermissionCheckFails() {
        Picture picture = new Picture();
        picture.setId(55L);
        when(pictureService.getPictureByIdWithCache(55L)).thenReturn(picture);
        doThrow(new IllegalArgumentException("图片不存在"))
                .when(picturePermissionService).assertCanView(picture, user);

        AgentTurnRequest request = new AgentTurnRequest();
        request.setMessage("查看这张图");
        request.setPictureId(55L);

        assertThrows(IllegalArgumentException.class, () -> service.start(2L, request, user));
        verify(chatService, never()).createTurn(any(), any(), any(), any(), any());
    }

    @Test
    void cancelMarksAllWaitingToolCallsCancelled() {
        AgentTurn turn = new AgentTurn();
        turn.setId(7L);
        turn.setChatId(2L);
        turn.setStatus(AgentTurnStatus.WAITING_CONFIRMATION);
        when(chatService.getOwnedTurn(7L, 1L)).thenReturn(turn);

        AgentToolCall waiting = new AgentToolCall();
        waiting.setId(10L);
        waiting.setTurnId(7L);
        waiting.setCallId("call-10");
        waiting.setToolName("edit_metadata");
        waiting.setDisplayName("编辑图片资料");
        waiting.setStatus(AgentToolCallStatus.WAITING_CONFIRMATION);
        when(toolCallMapper.selectList(any())).thenReturn(List.of(waiting));

        service.cancel(7L, 1L);

        assertEquals(AgentTurnStatus.CANCELLED, turn.getStatus());
        assertEquals(AgentToolCallStatus.CANCELLED, waiting.getStatus());
        assertEquals("CANCELLED", waiting.getConfirmationStatus());
        verify(toolCallMapper).updateById(waiting);
        verify(eventPublisher).publish(eq(7L), eq("tool.call.cancelled"), anyMap());
        verify(eventPublisher).publish(eq(7L), eq("turn.cancelled"), anyMap());
        verify(eventPublisher).complete(7L);
    }
}
