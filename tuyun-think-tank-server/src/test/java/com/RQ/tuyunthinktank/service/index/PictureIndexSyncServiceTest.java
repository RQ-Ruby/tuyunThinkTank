package com.RQ.tuyunthinktank.service.index;

import com.RQ.tuyunthinktank.mapper.PictureIndexSyncMapper;
import com.RQ.tuyunthinktank.model.entity.PictureIndexSync;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureIndexSyncServiceTest {

    @Mock
    private PictureIndexSyncMapper pictureIndexSyncMapper;
    @Mock
    private ApplicationEventPublisher applicationEventPublisher;
    @InjectMocks
    private PictureIndexSyncService service;

    @Test
    void batchStatusLookupUsesOneQuery() {
        PictureIndexSync sync = new PictureIndexSync();
        when(pictureIndexSyncMapper.selectList(any(QueryWrapper.class))).thenReturn(List.of(sync));

        List<PictureIndexSync> result = service.listByPictureIdsAndTarget(
                List.of(1L, 2L), PictureIndexSyncService.TARGET_VECTOR);

        assertSame(sync, result.get(0));
        verify(pictureIndexSyncMapper).selectList(any(QueryWrapper.class));
    }

    @Test
    void emptyBatchDoesNotQueryDatabase() {
        assertTrue(service.listByPictureIdsAndTarget(List.of(), PictureIndexSyncService.TARGET_VECTOR).isEmpty());
        verify(pictureIndexSyncMapper, never()).selectList(any(QueryWrapper.class));
    }
}