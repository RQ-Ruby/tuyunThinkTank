package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentAttachmentMapper;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AgentAttachmentServiceTest {

    private final AgentAttachmentMapper attachmentMapper = mock(AgentAttachmentMapper.class);
    private final AgentAttachmentService service = new AgentAttachmentService(attachmentMapper, new TuyunProperties());

    @Test
    void batchLookupPreservesRequestedOrderAndDuplicates() {
        AgentAttachment first = attachment("a", 7L);
        AgentAttachment second = attachment("b", 7L);
        when(attachmentMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(second, first));

        List<AgentAttachment> result = service.getOwned(List.of("a", "b", "a"), 7L);

        assertEquals(3, result.size());
        assertSame(first, result.get(0));
        assertSame(second, result.get(1));
        assertSame(first, result.get(2));
        verify(attachmentMapper).selectList(any(QueryWrapper.class));
    }

    @Test
    void missingAttachmentKeepsNotFoundSemantics() {
        when(attachmentMapper.selectList(any(QueryWrapper.class)))
                .thenReturn(List.of(attachment("a", 7L)));

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.getOwned(List.of("a", "missing"), 7L));

        assertEquals(ErrorCode.NOT_FOUND_ERROR.getCode(), error.getCode());
        assertEquals("附件不存在", error.getMessage());
        verify(attachmentMapper).selectList(any(QueryWrapper.class));
    }

    @Test
    void blankAttachmentIdFailsBeforeQuery() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> service.getOwned(List.of("a", " "), 7L));

        assertEquals(ErrorCode.PARAMS_ERROR.getCode(), error.getCode());
        verify(attachmentMapper, never()).selectList(any(QueryWrapper.class));
    }

    private AgentAttachment attachment(String id, Long userId) {
        AgentAttachment attachment = new AgentAttachment();
        attachment.setId(id);
        attachment.setUserId(userId);
        return attachment;
    }
}