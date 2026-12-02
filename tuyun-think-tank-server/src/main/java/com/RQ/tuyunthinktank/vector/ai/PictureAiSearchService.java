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
 * description: 大模型综合图片检索服务，负责检索计划、多路召回、视觉复核和统一排序
 *
 * @author richdu
 * @date 2026/12/2 18:10
 */
@Slf4j
@Service
public class PictureAiSearchService {

    private static final double VECTOR_ROUTE_WEIGHT = 1.0D;
    private static final double KEYWORD_ROUTE_WEIGHT = 0.72D;
    private static final double GRAPH_ROUTE_WEIGHT = 0.58D;
    private static final int RRF_BASE = 60;
    private static final int MAX_KEYWORD_CANDIDATES = 200;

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
     * description: 大模型理解查询后合并画面向量、标题简介标签和图谱召回，再交给视觉模型复核排序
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
        int desiredResults = Math.max(12, request.getCurrent() * request.getPageSize());
        int rerankLimit = Math.min(Math.max(12, vectorProperties.getAiRerankLimit()), desiredResults);
        int recallLimit = Math.max(36, rerankLimit * 3);
        Map<Long, RecallCandidate> candidates = new LinkedHashMap<>();

        recallByVector(plan, recallLimit, candidates);
        recallByMetadata(plan, spaceId, recallLimit, candidates);
        recallByGraph(plan, spaceId, rerankLimit, loginUser, candidates);

        List<Picture> visiblePictures = loadVisiblePictures(candidates.keySet(), spaceId, loginUser);
        Map<Long, Picture> pictureMap = new LinkedHashMap<>();
        for (Picture picture : visiblePictures) {
            pictureMap.put(picture.getId(), picture);
        }
        List<RecallCandidate> ranked = new ArrayList<>();
        for (RecallCandidate candidate : candidates.values()) {
            Picture picture = pictureMap.get(candidate.getPictureId());
            if (picture != null) {
                candidate.setPicture(picture);
                ranked.add(candidate);
            }
        }
        ranked.sort(Comparator.comparingDouble(RecallCandidate::getFusionScore).reversed()
                .thenComparing(RecallCandidate::getPictureId, Comparator.reverseOrder()));
        if (ranked.isEmpty()) {
            return emptyPage(request.getCurrent(), request.getPageSize());
        }

        List<RecallCandidate> rerankCandidates = new ArrayList<>(ranked.subList(0, Math.min(rerankLimit, ranked.size())));
        List<PictureVO> previews = new ArrayList<>(rerankCandidates.size());
        for (RecallCandidate candidate : rerankCandidates) {
            PictureVO preview = pictureService.getPictureVO(candidate.getPicture(), null);
            candidate.setPictureVO(preview);
            previews.add(preview);
        }

        Map<Long, Double> aiScores = Collections.emptyMap();
        try {
            aiScores = pictureVisionReranker.score(query, plan == null ? query : plan.getStructuredText(),
                    previews, vectorProperties.getAiRerankTimeoutMs());
        } catch (Exception e) {
            log.warn("AI 视觉复核失败，使用多路融合结果降级返回: {}", safeMessage(e));
        }

        List<PictureMatchVO> matches = buildMatches(rerankCandidates, aiScores);
        return toPage(matches, request.getCurrent(), request.getPageSize());
    }

    private void recallByVector(PictureQueryPlan plan, int limit, Map<Long, RecallCandidate> candidates) {
        List<String> queries = buildVectorQueries(plan);
        for (String query : queries) {
            try {
                List<PictureVectorCandidate> vectorCandidates = pictureVectorService.searchByText(
                        query, limit, "AI画面语义召回");
                addVectorCandidates(vectorCandidates, candidates);
            } catch (Exception e) {
                log.warn("AI 检索的画面向量召回失败: {}", safeMessage(e));
            }
        }
    }

    private List<String> buildVectorQueries(PictureQueryPlan plan) {
        LinkedHashSet<String> queries = new LinkedHashSet<>();
        if (plan != null && CollUtil.isNotEmpty(plan.getVisualQueries())) {
            for (String visualQuery : plan.getVisualQueries()) {
                if (StrUtil.isNotBlank(visualQuery)) {
                    queries.add(visualQuery.trim());
                }
                if (queries.size() >= 3) {
                    break;
                }
            }
        }
        if (queries.isEmpty() && plan != null) {
            if (StrUtil.isNotBlank(plan.getStructuredText())) {
                queries.add(plan.getStructuredText());
            } else if (StrUtil.isNotBlank(plan.getOriginalQuery())) {
                queries.add(plan.getOriginalQuery());
            }
        }
        return new ArrayList<>(queries);
    }

    private void addVectorCandidates(List<PictureVectorCandidate> vectorCandidates,
                                     Map<Long, RecallCandidate> candidates) {
        if (CollUtil.isEmpty(vectorCandidates)) {
            return;
        }
        int rank = 0;
        for (PictureVectorCandidate vectorCandidate : vectorCandidates) {
            if (vectorCandidate == null || vectorCandidate.getPictureId() == null) {
                continue;
            }
            rank++;
            RecallCandidate candidate = candidates.computeIfAbsent(vectorCandidate.getPictureId(),
                    RecallCandidate::new);
            candidate.addRouteScore(VECTOR_ROUTE_WEIGHT * reciprocalRank(rank), "画面语义");
            candidate.setVectorScore(vectorCandidate.getScore());
        }
    }

    private void recallByMetadata(PictureQueryPlan plan, Long spaceId, int limit,
                                  Map<Long, RecallCandidate> candidates) {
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
            log.warn("AI 检索的关键词召回失败: {}", safeMessage(e));
            return;
        }
        pictures.sort(Comparator.comparingInt((Picture picture) -> keywordHits(picture, terms)).reversed()
                .thenComparing(Picture::getUpdateTime, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(Picture::getId, Comparator.nullsLast(Comparator.reverseOrder())));
        int rank = 0;
        for (Picture picture : pictures) {
            if (rank >= limit) {
                break;
            }
            rank++;
            RecallCandidate candidate = candidates.computeIfAbsent(picture.getId(), RecallCandidate::new);
            candidate.addRouteScore(KEYWORD_ROUTE_WEIGHT * reciprocalRank(rank), "标题标签");
        }
    }

    private void recallByGraph(PictureQueryPlan plan, Long spaceId, int limit, User loginUser,
                               Map<Long, RecallCandidate> candidates) {
        List<String> terms = collectTerms(plan);
        if (terms.isEmpty()) {
            return;
        }
        int queryCount = 0;
        for (String term : terms) {
            if (queryCount >= 6) {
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
                int rank = 0;
                for (GraphPictureMatchVO record : result.getRecords()) {
                    if (record == null || record.getPicture() == null || record.getPicture().getId() == null) {
                        continue;
                    }
                    rank++;
                    RecallCandidate candidate = candidates.computeIfAbsent(record.getPicture().getId(),
                            RecallCandidate::new);
                    candidate.addRouteScore(GRAPH_ROUTE_WEIGHT * reciprocalRank(rank), "图谱关系");
                }
            } catch (Exception e) {
                log.warn("AI 检索的图谱召回失败，term={}: {}", term, safeMessage(e));
            }
        }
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

    private List<PictureMatchVO> buildMatches(List<RecallCandidate> candidates, Map<Long, Double> aiScores) {
        List<PictureMatchVO> matches = new ArrayList<>();
        boolean aiReranked = aiScores != null && !aiScores.isEmpty();
        int minimumScore = Math.max(0, Math.min(100, vectorProperties.getAiRerankMinScore()));
        for (RecallCandidate candidate : candidates) {
            Double score = aiScores == null ? null : aiScores.get(candidate.getPictureId());
            if (aiReranked && (score == null || score < minimumScore)) {
                continue;
            }
            PictureMatchVO match = new PictureMatchVO();
            match.setPicture(candidate.getPictureVO());
            if (score != null) {
                match.setScore(Math.max(0D, Math.min(1D, score / 100D)));
                match.setMatchReason("AI 视觉复核");
            } else {
                match.setScore(candidate.getVectorScore() == null ? 0.5D : candidate.getVectorScore());
                match.setMatchReason(candidate.buildReason());
            }
            matches.add(match);
        }
        if (aiReranked) {
            matches.sort(Comparator.comparing(PictureMatchVO::getScore, Comparator.nullsLast(Double::compareTo)).reversed()
                    .thenComparing(match -> match.getPicture().getId(), Comparator.reverseOrder()));
        } else {
            Map<Long, Double> fusion = new LinkedHashMap<>();
            for (RecallCandidate candidate : candidates) {
                fusion.put(candidate.getPictureId(), candidate.getFusionScore());
            }
            matches.sort(Comparator.comparingDouble((PictureMatchVO match) ->
                    fusion.getOrDefault(match.getPicture().getId(), 0D)).reversed());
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
            addTerm(terms, plan.getSubject());
            addTerm(terms, plan.getColorTone());
            addTerm(terms, plan.getScene());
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

    private double reciprocalRank(int rank) {
        return 1D / (RRF_BASE + Math.max(1, rank));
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

    private static class RecallCandidate {
        private final Long pictureId;
        private final List<String> routes = new ArrayList<>();
        private double fusionScore;
        private Double vectorScore;
        private Picture picture;
        private PictureVO pictureVO;

        private RecallCandidate(Long pictureId) {
            this.pictureId = pictureId;
        }

        private void addRouteScore(double score, String route) {
            fusionScore += score;
            if (!routes.contains(route)) {
                routes.add(route);
            }
        }

        private Long getPictureId() {
            return pictureId;
        }

        private double getFusionScore() {
            return fusionScore;
        }

        private Double getVectorScore() {
            return vectorScore;
        }

        private void setVectorScore(Double vectorScore) {
            this.vectorScore = vectorScore;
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

        private String buildReason() {
            return routes.isEmpty() ? "多路综合匹配" : String.join("、", routes);
        }
    }
}
