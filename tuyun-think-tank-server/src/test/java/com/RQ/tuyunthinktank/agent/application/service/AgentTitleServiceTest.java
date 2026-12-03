package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.infrastructure.ai.AgentModelClient;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentTitleServiceTest {

    @Mock
    private AgentModelClient modelClient;
    @Mock
    private AgentChatService chatService;
    @Mock
    private Executor titleExecutor;
    @InjectMocks
    private AgentTitleService titleService;

    @Test
    void genericChatGetsModelGeneratedTitle() {
        AgentChat chat = chat(11L, 7L, "新的图库对话");
        when(chatService.getOwnedChat(11L, 7L)).thenReturn(chat);
        when(chatService.isGenericChatTitle("新的图库对话")).thenReturn(true);
        when(modelClient.completeText(anyList(), eq(128))).thenReturn("\"蓝色海面检索\"");
        when(chatService.updateAutoTitleIfGeneric(eq(11L), eq(7L), anyString())).thenReturn(true);
        runExecutorInline();

        titleService.generateAfterFirstTurn(chat, "帮我找蓝色海面图片", "已经找到三张候选");

        ArgumentCaptor<String> title = ArgumentCaptor.forClass(String.class);
        verify(chatService).updateAutoTitleIfGeneric(eq(11L), eq(7L), title.capture());
        assertEquals("蓝色海面检索", title.getValue());
    }

    @Test
    void manuallyRenamedChatIsNotOverwritten() {
        AgentChat chat = chat(12L, 8L, "项目海景素材");
        when(chatService.getOwnedChat(12L, 8L)).thenReturn(chat);
        when(chatService.isGenericChatTitle("项目海景素材")).thenReturn(false);
        runExecutorInline();

        titleService.generateAfterFirstTurn(chat, "找海景图片", "已找到");

        verify(modelClient, never()).completeText(anyList(), eq(128));
        verify(chatService, never()).updateAutoTitleIfGeneric(eq(12L), eq(8L), anyString());
    }

    @Test
    void modelFailureFallsBackToUserQuestion() {
        AgentChat chat = chat(13L, 9L, "新的图库对话");
        when(chatService.getOwnedChat(13L, 9L)).thenReturn(chat);
        when(chatService.isGenericChatTitle("新的图库对话")).thenReturn(true);
        when(modelClient.completeText(anyList(), eq(128))).thenThrow(new IllegalStateException("upstream down"));
        when(chatService.updateAutoTitleIfGeneric(eq(13L), eq(9L), anyString())).thenReturn(true);
        runExecutorInline();

        titleService.generateAfterFirstTurn(chat, "找山水图片", "暂时没有找到");

        ArgumentCaptor<String> title = ArgumentCaptor.forClass(String.class);
        verify(chatService).updateAutoTitleIfGeneric(eq(13L), eq(9L), title.capture());
        assertEquals("找山水图片", title.getValue());
    }

    private AgentChat chat(Long id, Long userId, String title) {
        AgentChat chat = new AgentChat();
        chat.setId(id);
        chat.setUserId(userId);
        chat.setTitle(title);
        return chat;
    }

    private void runExecutorInline() {
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(0)).run();
            return null;
        }).when(titleExecutor).execute(org.mockito.ArgumentMatchers.any(Runnable.class));
    }
}