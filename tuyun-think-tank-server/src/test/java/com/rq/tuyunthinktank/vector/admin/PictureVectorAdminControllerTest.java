package com.rq.tuyunthinktank.vector.admin;

import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.service.index.PictureIndexSyncService;
import com.rq.tuyunthinktank.vector.PictureVectorProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureVectorAdminControllerTest {

    @Mock
    private PictureService pictureService;
    @Mock
    private PictureIndexSyncService pictureIndexSyncService;
    @Mock
    private PictureVectorProperties pictureVectorProperties;
    @InjectMocks
    private PictureVectorAdminController controller;

    @Test
    void retryBatchesExistingPicturesAndPreservesRequestOrder() {
        VectorIndexBatchRequest request = new VectorIndexBatchRequest();
        request.setPictureId(1L);
        request.setPictureIds(List.of(2L, 1L, 3L));
        when(pictureService.listByIds(anyCollection()))
                .thenReturn(List.of(picture(2L, 20), picture(1L, 10)));

        BaseResponse<Boolean> response = controller.retry(request);

        assertEquals(Boolean.TRUE, response.getData());
        verify(pictureService, never()).getById(1L);
        InOrder order = inOrder(pictureIndexSyncService);
        order.verify(pictureIndexSyncService).enqueueAfterCommit(
                1L, 10, List.of(PictureIndexSyncService.TARGET_VECTOR));
        order.verify(pictureIndexSyncService).enqueueAfterCommit(
                2L, 20, List.of(PictureIndexSyncService.TARGET_VECTOR));
        order.verify(pictureIndexSyncService).enqueueAfterCommit(
                1L, 10, List.of(PictureIndexSyncService.TARGET_VECTOR));
    }

    @Test
    void nullRetryRequestKeepsFalseResult() {
        assertEquals(Boolean.FALSE, controller.retry(null).getData());
        verify(pictureService, never()).listByIds(anyCollection());
    }

    private Picture picture(Long id, Integer revision) {
        Picture picture = new Picture();
        picture.setId(id);
        picture.setRevision(revision);
        return picture;
    }
}