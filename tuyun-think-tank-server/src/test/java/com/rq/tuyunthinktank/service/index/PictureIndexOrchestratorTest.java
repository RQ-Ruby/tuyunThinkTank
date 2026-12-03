package com.rq.tuyunthinktank.service.index;

import com.rq.tuyunthinktank.event.PictureIndexRequestedEvent;
import com.rq.tuyunthinktank.graph.PictureGraphService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.PictureIndexSync;
import com.rq.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.rq.tuyunthinktank.vector.PictureVectorService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureIndexOrchestratorTest {

    @Mock
    private PictureService pictureService;
    @Mock
    private PictureIndexSyncService pictureIndexSyncService;
    @Mock
    private PictureVectorService pictureVectorService;
    @Mock
    private PictureGraphService pictureGraphService;

    @InjectMocks
    private PictureIndexOrchestrator orchestrator;

    @Test
    void doesNotProcessWhenAnotherWorkerAlreadyOwnsRevision() {
        PictureIndexSync sync = sync(11L, 3, PictureIndexSyncService.STATUS_PENDING);
        when(pictureIndexSyncService.getByPictureAndTarget(101L, PictureIndexSyncService.TARGET_VECTOR))
                .thenReturn(sync);
        when(pictureIndexSyncService.markProcessing(11L, 3)).thenReturn(false);

        orchestrator.onPictureIndexRequested(new PictureIndexRequestedEvent(
                101L, 3, Collections.singletonList(PictureIndexSyncService.TARGET_VECTOR)));

        verifyNoInteractions(pictureService, pictureVectorService, pictureGraphService);
        verify(pictureIndexSyncService, never()).markSuccess(11L, 3);
    }

    @Test
    void completesCapturedRevisionAndRequeuesNewerPendingRevision() {
        PictureIndexSync sync = sync(12L, 4, PictureIndexSyncService.STATUS_PENDING);
        Picture picture = new Picture();
        picture.setId(102L);
        picture.setIsDraft(0);
        picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        when(pictureIndexSyncService.getByPictureAndTarget(102L, PictureIndexSyncService.TARGET_VECTOR))
                .thenReturn(sync);
        when(pictureIndexSyncService.markProcessing(12L, 4)).thenReturn(true);
        when(pictureService.getById(102L)).thenReturn(picture);
        when(pictureIndexSyncService.markSuccess(12L, 4)).thenReturn(true);
        when(pictureIndexSyncService.requeueIfPending(102L, PictureIndexSyncService.TARGET_VECTOR))
                .thenReturn(true);

        orchestrator.onPictureIndexRequested(new PictureIndexRequestedEvent(
                102L, 4, Collections.singletonList(PictureIndexSyncService.TARGET_VECTOR)));

        verify(pictureVectorService).indexPicture(picture);
        verify(pictureIndexSyncService).markSuccess(12L, 4);
        verify(pictureIndexSyncService).requeueIfPending(102L, PictureIndexSyncService.TARGET_VECTOR);
    }

    private PictureIndexSync sync(Long id, int desiredRevision, String status) {
        PictureIndexSync sync = new PictureIndexSync();
        sync.setId(id);
        sync.setPictureId(100L + id);
        sync.setTargetType(PictureIndexSyncService.TARGET_VECTOR);
        sync.setDesiredRevision(desiredRevision);
        sync.setProcessedRevision(desiredRevision - 1);
        sync.setStatus(status);
        return sync;
    }
}
