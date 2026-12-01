package com.RQ.tuyunthinktank.graph;

import com.RQ.tuyunthinktank.graph.vo.GraphPictureMatchVO;
import com.RQ.tuyunthinktank.graph.vo.GraphRecommendationVO;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureGraphServiceTest {

    @Mock
    private PictureService pictureService;
    @Mock
    private PicturePermissionService picturePermissionService;
    @Mock
    private UserService userService;
    @Mock
    private Neo4jHttpClient neo4jHttpClient;
    @Mock
    private GraphSyncRepository graphSyncRepository;

    @InjectMocks
    private PictureGraphService service;

    @Test
    void recommendRequiresSharedTagsAndUsesTagFirstCypher() {
        User user = new User();
        user.setId(99L);
        user.setUserRole("admin");
        Picture source = publishedPicture(1L, user.getId());
        Picture tagCandidate = publishedPicture(2L, user.getId());
        when(pictureService.getById(1L)).thenReturn(source);
        when(neo4jHttpClient.isEnabled()).thenReturn(true);
        when(neo4jHttpClient.execute(anyString(), anyMap())).thenReturn(List.of(
                candidateRow(2L, List.of("海边", "旅行"), List.of("模板")),
                candidateRow(4L, List.of("生活"), List.of("模板")),
                candidateRow(3L, List.of(), List.of("模板"))
        ));
        when(pictureService.listByIds(anyList())).thenReturn(List.of(tagCandidate));
        when(picturePermissionService.filterViewable(anyList(), eq(user)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        Page<PictureVO> voPage = new Page<>(1, 1);
        PictureVO pictureVO = new PictureVO();
        pictureVO.setId(2L);
        pictureVO.setName("海边旅行");
        voPage.setRecords(List.of(pictureVO));
        when(pictureService.getPictureVOPage(any(Page.class))).thenReturn(voPage);

        GraphRecommendationVO result = service.recommend(1L, 10, user);

        assertEquals(1, result.getRecords().size());
        GraphPictureMatchVO match = result.getRecords().get(0);
        assertEquals(List.of("海边", "旅行"), match.getSharedTags());
        assertEquals("共同标签：海边、旅行", match.getReason());
        assertFalse(match.getReason().contains("共同分类"));
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Long>> idsCaptor = ArgumentCaptor.forClass(List.class);
        verify(pictureService).listByIds(idsCaptor.capture());
        assertEquals(List.of(2L), idsCaptor.getValue());
        ArgumentCaptor<String> cypherCaptor = ArgumentCaptor.forClass(String.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> paramsCaptor = ArgumentCaptor.forClass(Map.class);
        verify(neo4jHttpClient).execute(cypherCaptor.capture(), paramsCaptor.capture());
        String cypher = cypherCaptor.getValue();
        assertTrue(cypher.contains("MATCH (source)-[:HAS_TAG]->(sharedTag:Tag)<-[:HAS_TAG]-(candidate:Picture)"));
        assertTrue(cypher.contains("ORDER BY sameTagSet DESC, sharedTagCount DESC"));
        assertTrue(cypher.contains("WHERE NOT tag IN $genericTags"));
        assertFalse(cypher.contains("HAS_TAG|IN_CATEGORY"));
        assertTrue(((java.util.Collection<?>) paramsCaptor.getValue().get("genericTags")).contains("生活"));
    }

    private Picture publishedPicture(Long id, Long userId) {
        Picture picture = new Picture();
        picture.setId(id);
        picture.setUserId(userId);
        picture.setIsDelete(0);
        picture.setIsDraft(0);
        picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        return picture;
    }

    private Map<String, Object> candidateRow(Long pictureId, List<String> tags, List<String> categories) {
        return Map.of(
                "pictureId", pictureId,
                "score", tags.isEmpty() ? 0 : 20,
                "sharedTags", tags,
                "sharedCategories", categories
        );
    }
}