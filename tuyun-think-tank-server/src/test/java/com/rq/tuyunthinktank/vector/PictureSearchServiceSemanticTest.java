package com.rq.tuyunthinktank.vector;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import com.rq.tuyunthinktank.service.PictureService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureSearchServiceSemanticTest {

    @Mock
    private PictureService pictureService;
    @Mock
    private PicturePermissionService picturePermissionService;
    @Mock
    private PictureVectorService pictureVectorService;
    @Mock
    private PictureEmbeddingClient pictureEmbeddingClient;
    @Spy
    private PictureVectorProperties vectorProperties = new PictureVectorProperties();
    @Spy
    private TuyunProperties tuyunProperties = new TuyunProperties();
    @InjectMocks
    private PictureSearchService pictureSearchService;

    @Test
    void semanticSearchUsesOriginalQueryForMultimodalTextVectorSearch() {
        String original = "官网首屏横幅，黑白，留白，横版";
        when(pictureVectorService.isReady()).thenReturn(true);
        when(pictureVectorService.searchByText(eq(original), anyInt(), eq("画面描述语义相似")))
                .thenReturn(Collections.emptyList());
        SemanticSearchRequest request = new SemanticSearchRequest();
        request.setQuery(original);

        Page<PictureMatchVO> result = pictureSearchService.semanticSearch(request, null);

        assertEquals(0, result.getRecords().size());
        verify(pictureVectorService).searchByText(eq(original), anyInt(), eq("画面描述语义相似"));
    }
}
