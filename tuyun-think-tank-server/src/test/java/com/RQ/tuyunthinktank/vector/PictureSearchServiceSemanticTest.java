package com.RQ.tuyunthinktank.vector;

import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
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
    @Mock
    private PictureQueryUnderstandingService pictureQueryUnderstandingService;
    @Spy
    private PictureVectorProperties vectorProperties = new PictureVectorProperties();
    @Spy
    private TuyunProperties tuyunProperties = new TuyunProperties();
    @InjectMocks
    private PictureSearchService pictureSearchService;

    @Test
    void semanticSearchUsesUnderstoodQueryForMultimodalTextVectorSearch() {
        String original = "官网首屏横幅，黑白，留白，横版";
        String structured = "主体：品牌主视觉\n场景：官网首屏\n光线：柔和\n色调：黑白\n构图：大面积留白\n画幅：横版\n排除项：无";
        when(pictureVectorService.isReady()).thenReturn(true);
        when(pictureQueryUnderstandingService.understand(original)).thenReturn(structured);
        when(pictureVectorService.searchByText(eq(structured), anyInt(), eq("画面描述语义相似")))
                .thenReturn(Collections.emptyList());
        SemanticSearchRequest request = new SemanticSearchRequest();
        request.setQuery(original);

        Page<PictureMatchVO> result = pictureSearchService.semanticSearch(request, null);

        assertEquals(0, result.getRecords().size());
        verify(pictureQueryUnderstandingService).understand(original);
        verify(pictureVectorService).searchByText(eq(structured), anyInt(), eq("画面描述语义相似"));
    }
}