package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.api.vo.AgentChatVO;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentChat;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentChatMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentFollowupMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentMessageMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentTurnMapper;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentChatServiceTest {

    @Mock
    private AgentChatMapper chatMapper;
    @Mock
    private AgentTurnMapper turnMapper;
    @Mock
    private AgentMessageMapper messageMapper;
    @Mock
    private AgentFollowupMapper followupMapper;
    @Mock
    private ObjectMapper objectMapper;
    @InjectMocks
    private AgentChatService chatService;

    @Test
    void deleteRejectsChatWithActiveTurn() {
        AgentChat chat = chat(21L, 7L, "待处理会话");
        when(chatMapper.selectForUpdate(21L)).thenReturn(chat);
        when(turnMapper.selectCount(any())).thenReturn(1L);

        BusinessException error = assertThrows(BusinessException.class,
                () -> chatService.deleteChat(21L, 7L));

        assertTrue(error.getMessage().contains("当前会话仍在处理"));
        verify(chatMapper, never()).deleteById(21L);
    }

    @Test
    void deleteSoftDeletesIdleChat() {
        AgentChat chat = chat(22L, 7L, "空闲会话");
        when(chatMapper.selectForUpdate(22L)).thenReturn(chat);
        when(turnMapper.selectCount(any())).thenReturn(0L);

        assertTrue(chatService.deleteChat(22L, 7L));
        verify(chatMapper).deleteById(22L);
    }

    @Test
    void renameTrimsAndPersistsTitle() {
        AgentChat chat = chat(23L, 7L, "旧标题");
        when(chatMapper.selectById(23L)).thenReturn(chat);
        when(chatMapper.updateById(chat)).thenReturn(1);

        AgentChatVO result = chatService.renameChat(23L, 7L, "  项目海景素材  ");

        assertEquals("项目海景素材", result.getTitle());
        assertEquals("项目海景素材", chat.getTitle());
        verify(chatMapper).updateById(chat);
    }

    private AgentChat chat(Long id, Long userId, String title) {
        AgentChat chat = new AgentChat();
        chat.setId(id);
        chat.setUserId(userId);
        chat.setTitle(title);
        chat.setIsDelete(0);
        return chat;
    }
}