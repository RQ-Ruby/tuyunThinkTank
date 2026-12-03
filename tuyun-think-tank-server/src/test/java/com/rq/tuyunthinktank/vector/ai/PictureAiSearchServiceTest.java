package com.rq.tuyunthinktank.vector.ai;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.graph.PictureGraphService;
import com.rq.tuyunthinktank.graph.dto.GraphExploreRequest;
import com.rq.tuyunthinktank.graph.vo.GraphExploreVO;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.service.PictureVOAssembler;
import com.rq.tuyunthinktank.vector.PictureMatchVO;
import com.rq.tuyunthinktank.vector.PictureQueryPlan;
import com.rq.tuyunthinktank.vector.PictureQueryUnderstandingService;
import com.rq.tuyunthinktank.vector.PictureVectorCandidate;
import com.rq.tuyunthinktank.vector.PictureVectorProperties;
import com.rq.tuyunthinktank.vector.PictureVectorService;
import com.rq.tuyunthinktank.vector.SemanticSearchRequest;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureAiSearchServiceTest {

    @Mock private PictureQueryUnderstandingService queryUnderstandingService;
    @Mock private PictureVectorService pictureVectorService;
    @Mock private PictureService pictureService;
    @Mock private PictureVOAssembler pictureVOAssembler;
    @Mock private PicturePermissionService picturePermissionService;
    @Mock private PictureGraphService pictureGraphService;
    @Mock private PictureVisionReranker pictureVisionReranker;
    @Spy private PictureVectorProperties vectorProperties = new PictureVectorProperties();
    @Spy private TuyunProperties tuyunProperties = new TuyunProperties();
    @InjectMocks private PictureAiSearchService pictureAiSearchService;

    @Test
    void aiSearchUsesIndependentRoutesAndVisionScoreOrder() {
        PictureQueryPlan plan = new PictureQueryPlan();
        plan.setOriginalQuery("蓝色");
        plan.setColorTone("蓝色");
        plan.setStructuredText("色调：蓝色\n排除项：无");
        plan.setKeywords(List.of("蓝色", "海水", "天空"));
        plan.setVisualQueries(List.of("蓝色海水与蓝色天空"));
        plan.setExclusions(Collections.emptyList());
        when(queryUnderstandingService.understandPlan("蓝色")).thenReturn(plan);
        when(pictureVectorService.isReady()).thenReturn(true);
        when(pictureVectorService.searchByText(eq("蓝色海水与蓝色天空"), anyInt(), anyString()))
                .thenReturn(List.of(new PictureVectorCandidate(1L, 0.36D, "AI画面语义召回"),
                        new PictureVectorCandidate(2L, 0.22D, "AI画面语义召回")));
        when(pictureService.list(any(QueryWrapper.class))).thenReturn(Collections.emptyList());
        when(pictureGraphService.explore(any(GraphExploreRequest.class), isNull()))
                .thenReturn(new GraphExploreVO());
        List<Picture> pictures = List.of(picture(1L, "深海蓝", "[\"蓝色\",\"海洋\"]"),
                picture(2L, "林间晨光", "[\"绿色\",\"森林\"]"));
        when(pictureService.listByIds(anyList())).thenReturn(pictures);
        when(picturePermissionService.filterViewable(anyList(), isNull())).thenReturn(pictures);
        when(pictureVOAssembler.toVOs(anyList())).thenAnswer(invocation -> {
            List<Picture> sources = invocation.getArgument(0);
            return sources.stream().map(source -> {
                PictureVO vo = new PictureVO();
                vo.setId(source.getId());
                vo.setName(source.getName());
                vo.setTags(List.of("蓝色", "海洋"));
                vo.setUrl("/gallery/22.jpg");
                vo.setThumbnailUrl("/gallery/22.jpg");
                return vo;
            }).toList();
        });
        when(pictureVisionReranker.score(eq("蓝色"), eq(plan.getStructuredText()), anyList(), anyMap(), anyInt()))
                .thenReturn(Map.of(1L, 95D, 2L, 20D));
        SemanticSearchRequest request = new SemanticSearchRequest();
        request.setQuery("蓝色");
        request.setAiEnabled(true);
        request.setCurrent(1);
        request.setPageSize(12);

        Page<PictureMatchVO> result = pictureAiSearchService.search(request, null);

        assertEquals(2, result.getTotal());
        assertEquals(1L, result.getRecords().get(0).getPicture().getId());
        assertEquals(0.95D, result.getRecords().get(0).getScore(), 0.0001D);
        assertEquals(0.20D, result.getRecords().get(1).getScore(), 0.0001D);
        assertEquals(true, result.getRecords().get(0).getMatchReason().startsWith("AI 视觉排序"));
    }

    private Picture picture(Long id, String name, String tags) {
        Picture picture = new Picture();
        picture.setId(id);
        picture.setName(name);
        picture.setTags(tags);
        picture.setIsDraft(0);
        picture.setReviewStatus(1);
        picture.setUrl("/gallery/22.jpg");
        picture.setThumbnailUrl("/gallery/22.jpg");
        return picture;
    }
}
