package com.RQ.tuyunthinktank.vector.ai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.graph.PictureGraphService;
import com.RQ.tuyunthinktank.graph.dto.GraphExploreRequest;
import com.RQ.tuyunthinktank.graph.vo.GraphExploreVO;
import com.RQ.tuyunthinktank.graph.vo.GraphPictureMatchVO;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.vector.PictureMatchVO;
import com.RQ.tuyunthinktank.vector.PictureQueryPlan;
import com.RQ.tuyunthinktank.vector.PictureQueryUnderstandingService;
import com.RQ.tuyunthinktank.vector.PictureVectorCandidate;
import com.RQ.tuyunthinktank.vector.PictureVectorProperties;
import com.RQ.tuyunthinktank.vector.PictureVectorService;
import com.RQ.tuyunthinktank.vector.SemanticSearchRequest;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * description: AI 综合图片检索服务，分别执行多条检索路线，再把独立结果交给视觉模型自行识图排序
 *
 * @author richdu
 * @date 2026/12/2 18:10
 */
@Slf4j
@Service
public class PictureAiSearchService {

    private static final int MAX_KEYWORD_CANDIDATES = 200;
    private static final int MAX_GRAPH_QUERIES = 6;

    @Resource
    private PictureQueryUnderstandingService queryUnderstandingService;

    @Resource
    private PictureVectorService pictureVectorService;

    @Resource
    private PictureService pictureService;

    @Resource
    private PicturePermissionService picturePermissionService;

    @Resource
    private PictureGraphService pictureGraphService;

    @Resource
    private PictureVisionReranker pictureVisionReranker;

    @Resource
    private PictureVectorProperties vectorProperties;

    @Resource
    private TuyunProperties tuyunProperties;

    /**
     * name: AI 综合图片检索
     * description: 各检索路线独立召回，不计算固定路线权重，统一候选交给视觉模型自行判断和排序
     *
     * @author richdu
     * @date 2026/12/2 18:10
     * @param request 检索请求
     * @param loginUser 当前用户，允许为空
     * @return {@link Page<PictureMatchVO>}
     */
    public Page<PictureMatchVO> search(SemanticSearchRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        validatePage(request.getCurrent(), request.getPageSize());
        String query = firstNotBlank(request.getQuery(), request.getSearchText());
        ThrowUtils.throwIf(StrUtil.isBlank(query), ErrorCode.PARAMS_ERROR, "画面描述不能为空");
        if (query.length() > 1000) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "画面描述不能超过 1000 字");
        }
        if (!pictureVectorService.isReady()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "pgvector 向量索引未启用");
        }
        Long spaceId = request.getSpaceId();
        if (spaceId != null) {
            picturePermissionService.assertCanViewSpace(spaceId, loginUser);
        }

        PictureQueryPlan plan = queryUnderstandingService.understandPlan(query);
        int desiredResults = Math.max(16, request.getCurrent() * request.getPageSize());
        int rerankLimit = Math.min(Math.max(12, vectorProperties.getAiRerankLimit()), desiredResults);
        int recallLimit = Math.max(36, rerankLimit * 3);
        Map<Long, RecallCandidate> candidates = new LinkedHashMap<>();
        List<RouteRecall> routes = new ArrayList<>();

        recallByVector(plan, recallLimit, candidates, routes);
        recallByMetadata(plan, spaceId, recallLimit, candidates, routes);
        recallByGraph(plan, spaceId, rerankLimit, loginUser, candidates, routes);

        List<Picture> visiblePictures = loadVisiblePictures(candidates.keySet(), spaceId, loginUser);
        Map<Long, Picture> pictureMap = new LinkedHashMap<>();
        for (Picture picture : visiblePictures) {
            pictureMap.put(picture.getId(), picture);
        }
        List<RecallCandidate> orderedCandidates = interleaveVisibleCandidates(routes, candidates, pictureMap, rerankLimit);
        if (orderedCandidates.isEmpty()) {
            return emptyPage(request.getCurrent(), request.getPageSize());
        }

        List<PictureVO> previews = new ArrayList<>(orderedCandidates.size());
        Map<Long, List<String>> routeMembership = new LinkedHashMap<>();
        for (RecallCandidate candidate : orderedCandidates) {
            PictureVO preview = pictureService.getPictureVO(candidate.getPicture(), null);
            candidate.setPictureVO(preview);
            previews.add(preview);
            routeMembership.put(candidate.getPictureId(), new ArrayList<>(candidate.getRoutes()));
        }

        Map<Long, Double> aiScores = Collections.emptyMap();
        boolean aiEvaluated = false;
        try {
            aiScores = pictureVisionReranker.score(query,
                    plan == null ? query : plan.getStructuredText(), previews, routeMembership,
                    vectorProperties.getAiRerankTimeoutMs());
            aiEvaluated = true;
        } catch (Exception e) {
            log.warn("AI 视觉排序失败，按各路线独立召回顺序降级返回: {}", safeMessage(e));
        }

        List<PictureMatchVO> matches = buildMatches(orderedCandidates, aiScores, aiEvaluated);
        return toPage(matches, request.getCurrent(), request.getPageSize());
    }

    private void recallByVector(PictureQueryPlan plan, int limit,
                                Map<Long, RecallCandidate> candidates, List<RouteRecall> routes) {
        List<String> queries = buildVectorQueries(plan);
        if (queries.isEmpty()) {
            return;
        }
        RouteRecall route = new RouteRecall("文字语义");
        for (String query : queries) {
            try {
                List<PictureVectorCandidate> vectorCandidates = pictureVectorService.searchByText(
                        query, limit, "文字语义独立召回");
                addVectorCandidates(vectorCandidates, route, candidates);
            } catch (Exception e) {
                log.warn("AI 检索的文字语义路线失败: {}", safeMessage(e));
            }
        }
        if (!route.pictureIds.isEmpty()) {
            routes.add(route);
        }
    }

    private List<String> buildVectorQueries(PictureQueryPlan plan) {
        LinkedHashSet<String> queries = new LinkedHashSet<>();
        if (plan == null) {
            return new ArrayList<>();
        }
        if (CollUtil.isNotEmpty(plan.getVisualQueries())) {
            for (String visualQuery : plan.getVisualQueries()) {
                if (StrUtil.isNotBlank(visualQuery)) {
                    queries.add(visualQuery.trim());
                }
                if (queries.size() >= 3) {
                    break;
                }
            }
        }
        if (queries.isEmpty() && StrUtil.isNotBlank(plan.getStructuredText())) {
            queries.add(plan.getStructuredText());
        }
        if (queries.isEmpty() && StrUtil.isNotBlank(plan.getOriginalQuery())) {
            queries.add(plan.getOriginalQuery());
        }
        return new ArrayList<>(queries);
    }

    private void addVectorCandidates(List<PictureVectorCandidate> vectorCandidates,
                                     RouteRecall route, Map<Long, RecallCandidate> candidates) {
        if (CollUtil.isEmpty(vectorCandidates)) {
            return;
        }
        for (PictureVectorCandidate vectorCandidate : vectorCandidates) {
            if (vectorCandidate == null || vectorCandidate.getPictureId() == null) {
                continue;
            }
            addRouteCandidate(route, vectorCandidate.getPictureId(), candidates);
        }
    }

    private void recallByMetadata(PictureQueryPlan plan, Long spaceId, int limit,
                                  Map<Long, RecallCandidate> candidates, List<RouteRecall> routes) {
        List<String> terms = collectTerms(plan);
        if (terms.isEmpty()) {
            return;
        }
        QueryWrapper<Picture> wrapper = publishedWrapper(spaceId);
        wrapper.and(query -> appendLikeCondition(query, terms));
        wrapper.last("LIMIT " + MAX_KEYWORD_CANDIDATES);
        List<Picture> pictures;
        try {
            pictures = pictureService.list(wrapper);
        } catch (Exception e) {
            log.warn("AI 检索的关键词路线失败: {}", safeMessage(e));
            return;
        }
        pictures.sort(Comparator.comparingInt((Picture picture) -> keywordHits(picture, terms)).reversed()
                .thenComparing(Picture::getUpdateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Picture::getId, Comparator.nullsLast(Comparator.reverseOrder())));
        RouteRecall route = new RouteRecall("关键词");
        for (Picture picture : pictures) {
            if (route.pictureIds.size() >= limit) {
                break;
            }
            addRouteCandidate(route, picture.getId(), candidates);
        }
        if (!route.pictureIds.isEmpty()) {
            routes.add(route);
        }
    }

    private void recallByGraph(PictureQueryPlan plan, Long spaceId, int limit, User loginUser,
                               Map<Long, RecallCandidate> candidates, List<RouteRecall> routes) {
        List<String> terms = collectTerms(plan);
        if (terms.isEmpty()) {
            return;
        }
        RouteRecall route = new RouteRecall("图谱关系");
        int queryCount = 0;
        for (String term : terms) {
            if (queryCount >= MAX_GRAPH_QUERIES) {
                break;
            }
            queryCount++;
            GraphExploreRequest request = new GraphExploreRequest();
            request.setTags(Collections.singletonList(term));
            request.setSpaceId(spaceId);
            request.setCurrent(1);
            request.setPageSize(Math.max(1, Math.min(limit, 18)));
            try {
                GraphExploreVO result = pictureGraphService.explore(request, loginUser);
                if (result == null || CollUtil.isEmpty(result.getRecords())) {
                    continue;
                }
                for (GraphPictureMatchVO record : result.getRecords()) {
                    if (record == null || record.getPicture() == null || record.getPicture().getId() == null) {
                        continue;
                    }
                    addRouteCandidate(route, record.getPicture().getId(), candidates);
                }
            } catch (Exception e) {
                log.warn("AI 检索的图谱路线失败，term={}: {}", term, safeMessage(e));
            }
        }
        if (!route.pictureIds.isEmpty()) {
            routes.add(route);
        }
    }

    private void addRouteCandidate(RouteRecall route, Long pictureId,
                                   Map<Long, RecallCandidate> candidates) {
        if (pictureId == null || route.pictureIds.contains(pictureId)) {
            return;
        }
        route.pictureIds.add(pictureId);
        RecallCandidate candidate = candidates.computeIfAbsent(pictureId, RecallCandidate::new);
        candidate.getRoutes().add(route.name);
    }

    private List<Picture> loadVisiblePictures(Set<Long> ids, Long spaceId, User loginUser) {
        if (CollUtil.isEmpty(ids)) {
            return Collections.emptyList();
        }
        List<Picture> pictures = pictureService.listByIds(new ArrayList<>(ids));
        List<Picture> published = new ArrayList<>();
        for (Picture picture : pictures) {
            if (isPublished(picture) && (spaceId == null || Objects.equals(spaceId, picture.getSpaceId()))) {
                published.add(picture);
            }
        }
        return picturePermissionService.filterViewable(published, loginUser);
    }

    private List<RecallCandidate> interleaveVisibleCandidates(List<RouteRecall> routes,
                                                               Map<Long, RecallCandidate> candidates,
                                                               Map<Long, Picture> pictureMap,
                                                               int limit) {
        List<RecallCandidate> result = new ArrayList<>();
        Set<Long> added = new LinkedHashSet<>();
        int depth = 0;
        boolean found = true;
        while (result.size() < limit && found) {
            found = false;
            for (RouteRecall route : routes) {
                if (depth >= route.pictureIds.size()) {
                    continue;
                }
                Long pictureId = route.pictureIds.get(depth);
                RecallCandidate candidate = candidates.get(pictureId);
                Picture picture = pictureMap.get(pictureId);
                if (candidate == null || picture == null || !added.add(pictureId)) {
                    continue;
                }
                candidate.setPicture(picture);
                result.add(candidate);
                found = true;
                if (result.size() >= limit) {
                    break;
                }
            }
            depth++;
        }
        return result;
    }

    private List<PictureMatchVO> buildMatches(List<RecallCandidate> candidates, Map<Long, Double> aiScores,
                                               boolean aiEvaluated) {
        List<PictureMatchVO> matches = new ArrayList<>();
        boolean aiRanked = aiEvaluated;
        for (RecallCandidate candidate : candidates) {
            Double score = aiScores == null ? null : aiScores.get(candidate.getPictureId());
            if (aiRanked && score == null) {
                continue;
            }
            PictureMatchVO match = new PictureMatchVO();
            match.setPicture(candidate.getPictureVO());
            match.setScore(score == null ? null : Math.max(0D, Math.min(1D, score / 100D)));
            String routeText = String.join("、", candidate.getRoutes());
            match.setMatchReason(aiRanked
                    ? "AI 视觉排序 · 独立来源：" + routeText
                    : "独立检索候选 · 来源：" + routeText);
            matches.add(match);
        }
        if (aiRanked) {
            matches.sort(Comparator.comparing((PictureMatchVO match) -> aiScores.get(match.getPicture().getId()),
                            Comparator.nullsLast(Double::compareTo)).reversed());
        }
        return matches;
    }

    private void appendLikeCondition(QueryWrapper<Picture> query, List<String> terms) {
        boolean first = true;
        for (String term : terms) {
            if (!first) {
                query.or();
            }
            first = false;
            query.like("name", term)
                    .or().like("introduction", term)
                    .or().like("category", term)
                    .or().like("tags", term);
        }
    }

    private QueryWrapper<Picture> publishedWrapper(Long spaceId) {
        QueryWrapper<Picture> wrapper = new QueryWrapper<>();
        wrapper.eq("reviewStatus", PictureReviewStatusEnum.PASS.getValue());
        wrapper.and(query -> query.isNull("isDraft").or().eq("isDraft", 0));
        if (spaceId != null) {
            wrapper.eq("spaceId", spaceId);
        }
        return wrapper;
    }

    private List<String> collectTerms(PictureQueryPlan plan) {
        LinkedHashSet<String> terms = new LinkedHashSet<>();
        if (plan != null) {
            addTerm(terms, plan.getOriginalQuery());
            addTerm(terms, plan.getSubject());
            addTerm(terms, plan.getScene());
            addTerm(terms, plan.getColorTone());
            if (CollUtil.isNotEmpty(plan.getKeywords())) {
                for (String keyword : plan.getKeywords()) {
                    addTerm(terms, keyword);
                }
            }
            if (CollUtil.isNotEmpty(plan.getMustInclude())) {
                for (String requirement : plan.getMustInclude()) {
                    addTerm(terms, requirement);
                }
            }
        }
        return new ArrayList<>(terms);
    }

    private void addTerm(Set<String> terms, String value) {
        if (StrUtil.isBlank(value) || terms.size() >= 20) {
            return;
        }
        String term = value.trim();
        if (term.length() <= 30) {
            terms.add(term);
        }
    }

    private int keywordHits(Picture picture, List<String> terms) {
        String text = StrUtil.blankToDefault(picture.getName(), "") + " "
                + StrUtil.blankToDefault(picture.getIntroduction(), "") + " "
                + StrUtil.blankToDefault(picture.getCategory(), "") + " "
                + StrUtil.blankToDefault(picture.getTags(), "");
        int hits = 0;
        for (String term : terms) {
            if (text.contains(term)) {
                hits++;
            }
        }
        return hits;
    }

    private boolean isPublished(Picture picture) {
        return picture != null
                && !Integer.valueOf(1).equals(picture.getIsDraft())
                && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
    }

    private Page<PictureMatchVO> toPage(List<PictureMatchVO> matches, int current, int pageSize) {
        Page<PictureMatchVO> page = new Page<>(current, pageSize, matches.size());
        long fromLong = (long) (current - 1) * pageSize;
        if (fromLong >= matches.size()) {
            page.setRecords(Collections.emptyList());
            return page;
        }
        int from = (int) fromLong;
        int to = (int) Math.min((long) matches.size(), fromLong + pageSize);
        page.setRecords(new ArrayList<>(matches.subList(from, to)));
        return page;
    }

    private Page<PictureMatchVO> emptyPage(int current, int pageSize) {
        Page<PictureMatchVO> page = new Page<>(current, pageSize, 0);
        page.setRecords(Collections.emptyList());
        return page;
    }

    private void validatePage(int current, int pageSize) {
        if (current <= 0 || pageSize <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页参数错误");
        }
        int maxPageSize = Math.max(1, tuyunProperties.getBatch().getMaxPageSize());
        if (pageSize > maxPageSize) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "单页数量超过配置限制");
        }
    }

    private String firstNotBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private String safeMessage(Exception error) {
        String message = error == null ? null : error.getMessage();
        if (StrUtil.isBlank(message)) {
            return "未知错误";
        }
        return message.length() <= 160 ? message : message.substring(0, 160);
    }

    private static class RouteRecall {
        private final String name;
        private final List<Long> pictureIds = new ArrayList<>();

        private RouteRecall(String name) {
            this.name = name;
        }
    }

    private static class RecallCandidate {
        private final Long pictureId;
        private final Set<String> routes = new LinkedHashSet<>();
        private Picture picture;
        private PictureVO pictureVO;

        private RecallCandidate(Long pictureId) {
            this.pictureId = pictureId;
        }

        private Long getPictureId() {
            return pictureId;
        }

        private Set<String> getRoutes() {
            return routes;
        }

        private Picture getPicture() {
            return picture;
        }

        private void setPicture(Picture picture) {
            this.picture = picture;
        }

        private PictureVO getPictureVO() {
            return pictureVO;
        }

        private void setPictureVO(PictureVO pictureVO) {
            this.pictureVO = pictureVO;
        }
    }
}
