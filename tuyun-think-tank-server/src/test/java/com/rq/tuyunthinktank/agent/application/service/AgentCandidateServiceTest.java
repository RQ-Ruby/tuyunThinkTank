package com.rq.tuyunthinktank.agent.application.service;

import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentCandidateBatch;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentCandidateItem;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.AgentSelection;
import com.rq.tuyunthinktank.agent.domain.react.AgentSelectionView;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentCandidateBatchMapper;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentCandidateItemMapper;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentSelectionMapper;
import com.rq.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AgentCandidateServiceTest {

    @Mock
    private AgentCandidateBatchMapper batchMapper;
    @Mock
    private AgentCandidateItemMapper itemMapper;
    @Mock
    private AgentSelectionMapper selectionMapper;
    @Mock
    private AgentEventPublisher eventPublisher;
    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private AgentCandidateService service;

    @BeforeAll
    static void initializeMybatisLambdaMetadata() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentSelection.class);
    }

    @Test
    void firstSelectionInsertsOneActiveSelection() {
        when(itemMapper.selectOne(any(QueryWrapper.class))).thenReturn(candidateItem());
        when(batchMapper.selectById(31L)).thenReturn(candidateBatch());
        when(selectionMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

        Map<String, Object> result = service.select(11L, 31L, 21L, true, 99L);

        assertEquals(true, result.get("selected"));
        assertEquals(41L, result.get("pictureId"));
        assertEquals(1, result.get("sequenceNo"));
        verify(selectionMapper).update(isNull(), any(LambdaUpdateWrapper.class));
        ArgumentCaptor<AgentSelection> captor = ArgumentCaptor.forClass(AgentSelection.class);
        verify(selectionMapper).insert(captor.capture());
        AgentSelection inserted = captor.getValue();
        assertEquals(11L, inserted.getChatId());
        assertEquals(31L, inserted.getBatchId());
        assertEquals(21L, inserted.getItemId());
        assertEquals(41L, inserted.getPictureId());
        assertEquals(1, inserted.getIsActive());
        verify(selectionMapper, never()).updateById(any(AgentSelection.class));
    }

    @Test
    void staleCandidateReturnsUserFacingBusinessError() {
        when(itemMapper.selectOne(any(QueryWrapper.class))).thenReturn(null);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service.select(11L, 31L, 21L, true, 99L));

        assertEquals(ErrorCode.PARAMS_ERROR.getCode(), exception.getCode());
        assertTrue(exception.getMessage().contains("重新搜索"));
        verify(selectionMapper, never()).update(isNull(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void cancelDeactivatesCurrentSelectionWithoutInsertingOrReselecting() {
        when(itemMapper.selectOne(any(QueryWrapper.class))).thenReturn(candidateItem());
        when(batchMapper.selectById(31L)).thenReturn(candidateBatch());

        Map<String, Object> result = service.select(11L, 31L, 21L, false, 99L);

        assertEquals(false, result.get("selected"));
        verify(selectionMapper).update(isNull(), any(LambdaUpdateWrapper.class));
        verify(selectionMapper, never()).selectOne(any(QueryWrapper.class));
        verify(selectionMapper, never()).insert(any(AgentSelection.class));
    }

    @Test
    void reselectingAfterCancelReusesExistingUniqueRow() {
        AgentSelection existing = new AgentSelection();
        existing.setId(77L);
        existing.setChatId(11L);
        existing.setBatchId(31L);
        existing.setItemId(21L);
        existing.setIsActive(0);
        when(itemMapper.selectOne(any(QueryWrapper.class))).thenReturn(candidateItem());
        when(batchMapper.selectById(31L)).thenReturn(candidateBatch());
        when(selectionMapper.selectOne(any(QueryWrapper.class))).thenReturn(existing);

        service.select(11L, 31L, 21L, true, 99L);

        verify(selectionMapper).updateById(existing);
        verify(selectionMapper, never()).insert(any(AgentSelection.class));
        assertTrue(Integer.valueOf(1).equals(existing.getIsActive()));
        assertEquals(41L, existing.getPictureId());
        assertEquals(99L, existing.getSelectedBy());
    }

    @Test
    void activeSelectionsBatchesItemsAndPreservesSelectionOrder() {
        AgentSelection first = selection(21L, 41L);
        AgentSelection second = selection(22L, 42L);
        when(selectionMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(first, second));
        AgentCandidateItem firstItem = candidateItem(21L, 1, 41L);
        AgentCandidateItem secondItem = candidateItem(22L, 2, 42L);
        when(itemMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(secondItem, firstItem));

        List<AgentSelectionView> views = service.activeSelections(11L);

        assertEquals(2, views.size());
        assertEquals(1, views.get(0).getSequenceNo());
        assertEquals(2, views.get(1).getSequenceNo());
        verify(itemMapper).selectList(any(QueryWrapper.class));
    }
    private AgentCandidateItem candidateItem() {
        AgentCandidateItem item = new AgentCandidateItem();
        item.setId(21L);
        item.setBatchId(31L);
        item.setSequenceNo(1);
        item.setPictureId(41L);
        item.setPictureRevision(2);
        item.setSnapshotJson("{}");
        return item;
    }

    private AgentSelection selection(Long itemId, Long pictureId) {
        AgentSelection selection = new AgentSelection();
        selection.setChatId(11L);
        selection.setBatchId(31L);
        selection.setItemId(itemId);
        selection.setPictureId(pictureId);
        selection.setPictureRevision(2);
        return selection;
    }

    private AgentCandidateItem candidateItem(Long id, int sequenceNo, Long pictureId) {
        AgentCandidateItem item = new AgentCandidateItem();
        item.setId(id);
        item.setBatchId(31L);
        item.setSequenceNo(sequenceNo);
        item.setPictureId(pictureId);
        return item;
    }
    private AgentCandidateBatch candidateBatch() {
        AgentCandidateBatch batch = new AgentCandidateBatch();
        batch.setId(31L);
        batch.setChatId(11L);
        return batch;
    }
}