package com.rq.tuyunthinktank.vector;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.exception.ThrowUtils;
import com.rq.tuyunthinktank.model.PicturePublicationRules;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.service.PictureVOAssembler;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * 三期统一图片搜索服务。
 *
 * <p>关键词走 MySQL；画面描述和相似图走 pgvector。所有候选最终都回到 MySQL
 * 校验发布状态，并用类图中的权限服务做最终过滤。</p>
 */
@Slf4j
@Service
public class PictureSearchService {

    private static final int MAX_EXPANSION_ROUNDS = 10;

    @Resource
    private PictureService pictureService;

    @Resource
    private PicturePermissionService picturePermissionService;

    @Resource
    private PictureVOAssembler pictureVOAssembler;

    @Resource
    private PictureVectorService pictureVectorService;

    @Resource
    private PictureEmbeddingClient pictureEmbeddingClient;

    @Resource
    private PictureVectorProperties vectorProperties;

    @Resource
    private TuyunProperties tuyunProperties;

    /**
     * 关键词搜索。
     *
     * @param request   请求
     * @param loginUser 当前用户，允许为空
     * @return 分页结果
     */
    public Page<PictureMatchVO> keywordSearch(KeywordSearchRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        PictureMatchPageFactory.validatePage(request.getCurrent(), request.getPageSize(), tuyunProperties);
        String keyword = firstNotBlank(request.getKeyword(), request.getSearchText());
        if (StrUtil.isNotBlank(keyword) && keyword.length() > 200) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "搜索词不能超过 200 字");
        }
        Long spaceId = request.getSpaceId();
        if (spaceId != null) {
            picturePermissionService.assertCanViewSpace(spaceId, loginUser);
        }
        List<String> terms = StrUtil.isBlank(keyword) ? new ArrayList<>() : splitTerms(keyword);

        QueryWrapper<Picture> wrapper = new QueryWrapper<>();
        wrapper.eq("reviewStatus", PictureReviewStatusEnum.PASS.getValue());
        wrapper.and(qw -> qw.isNull("isDraft").or().eq("isDraft", 0));
        if (spaceId != null) {
            wrapper.eq("spaceId", spaceId);
        }
        if (StrUtil.isNotBlank(request.getCategory())) {
            wrapper.eq("category", request.getCategory().trim());
        }
        if (CollUtil.isNotEmpty(request.getTags())) {
            for (String tag : request.getTags()) {
                if (StrUtil.isNotBlank(tag)) {
                    wrapper.like("tags", "\"" + tag.trim() + "\"");
                }
            }
        }
        for (String term : terms) {
            wrapper.and(qw -> qw.like("name", term)
                    .or().like("introduction", term)
                    .or().like("category", term)
                    .or().like("tags", term));
        }
        wrapper.orderByDesc("updateTime");
        List<Picture> candidates = pictureService.list(wrapper);
        List<Picture> visible = picturePermissionService.filterViewable(candidates, loginUser);

        List<RankedPicture> ranked = new ArrayList<>();
        for (Picture picture : visible) {
            RankedPicture item = rankPicture(picture, terms);
            if (item != null) {
                ranked.add(item);
            }
        }
        Collections.sort(ranked, new Comparator<RankedPicture>() {
            @Override
            public int compare(RankedPicture left, RankedPicture right) {
                int scoreCompare = Integer.compare(right.score, left.score);
                if (scoreCompare != 0) {
                    return scoreCompare;
                }
                if (left.picture.getUpdateTime() == null && right.picture.getUpdateTime() == null) {
                    return Long.compare(defaultLong(right.picture.getId()), defaultLong(left.picture.getId()));
                }
                if (left.picture.getUpdateTime() == null) {
                    return 1;
                }
                if (right.picture.getUpdateTime() == null) {
                    return -1;
                }
                return right.picture.getUpdateTime().compareTo(left.picture.getUpdateTime());
            }
        });

        List<Picture> orderedPictures = ranked.stream().map(item -> item.picture).toList();
        Map<Long, User> userMap = pictureVOAssembler.loadUsers(orderedPictures);
        pictureVOAssembler.requireUsers(orderedPictures, userMap);
        return toRankedPage(ranked, userMap, request.getCurrent(), request.getPageSize());
    }

    /**
     * 画面描述语义搜索：直接把用户原文编码为多模态文字向量，再做像素向量检索。
     *
     * @param request   请求
     * @param loginUser 当前用户，允许为空
     * @return 分页结果
     */
    public Page<PictureMatchVO> semanticSearch(SemanticSearchRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        PictureMatchPageFactory.validatePage(request.getCurrent(), request.getPageSize(), tuyunProperties);
        String query = firstNotBlank(request.getQuery(), request.getSearchText());
        ThrowUtils.throwIf(StrUtil.isBlank(query), ErrorCode.PARAMS_ERROR, "画面描述不能为空");
        if (query.length() > 1000) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "画面描述不能超过 1000 字");
        }
        ensureVectorReady();
        Long spaceId = request.getSpaceId();
        if (spaceId != null) {
            picturePermissionService.assertCanViewSpace(spaceId, loginUser);
        }
        final String finalQuery = query.trim();
        return searchWithPermission(new CandidateProvider() {
            @Override
            public List<PictureVectorCandidate> search(int limit) {
                return pictureVectorService.searchByText(finalQuery, limit, "画面描述语义相似");
            }
        }, request.getCurrent(), request.getPageSize(), spaceId, loginUser);
    }

    /**
     * 以已有图片作为参考图查找相似图片。
     *
     * @param request   请求
     * @param loginUser 当前用户
     * @return 分页结果
     */
    public Page<PictureMatchVO> similarByPicture(SimilarSearchRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null || request.getPictureId() == null,
                ErrorCode.PARAMS_ERROR, "参考图片 ID 不能为空");
        PictureMatchPageFactory.validatePage(request.getCurrent(), request.getPageSize(), tuyunProperties);
        ensureVectorReady();
        Long spaceId = request.getSpaceId();
        if (spaceId != null) {
            picturePermissionService.assertCanViewSpace(spaceId, loginUser);
        }
        final Picture source = pictureService.getById(request.getPictureId());
        ThrowUtils.throwIf(source == null, ErrorCode.NOT_FOUND_ERROR, "参考图片不存在");
        picturePermissionService.assertCanView(source, loginUser);
        ThrowUtils.throwIf(!PicturePublicationRules.isPublished(source), ErrorCode.PARAMS_ERROR, "只有已发布图片可以作为参考图");
        if (spaceId != null && !Objects.equals(spaceId, source.getSpaceId())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参考图片不属于指定空间");
        }

        // 已有向量会复用；只有来源哈希或模型版本变化时才重新生成。
        pictureVectorService.indexPicture(source);
        final Long sourceId = source.getId();
        return searchWithPermission(new CandidateProvider() {
            @Override
            public List<PictureVectorCandidate> search(int limit) {
                return pictureVectorService.searchByPictureId(sourceId, limit, "与参考图画面相似");
            }
        }, request.getCurrent(), request.getPageSize(), spaceId, loginUser);
    }

    /**
     * 以上传的临时参考图查找相似图片。参考图不会保存，也不写入向量表。
     *
     * @param file      参考图
     * @param spaceId   可选空间
     * @param current   当前页
     * @param pageSize  每页数量
     * @param loginUser 当前用户
     * @return 分页结果
     */
    public Page<PictureMatchVO> similarByFile(MultipartFile file, Long spaceId, int current,
                                               int pageSize, User loginUser) {
        PictureMatchPageFactory.validatePage(current, pageSize, tuyunProperties);
        ensureVectorReady();
        if (spaceId != null) {
            picturePermissionService.assertCanViewSpace(spaceId, loginUser);
        }
        final List<Double> vector = pictureEmbeddingClient.embedReferenceImage(file);
        return searchWithPermission(new CandidateProvider() {
            @Override
            public List<PictureVectorCandidate> search(int limit) {
                return pictureVectorService.searchByVector(vector, limit, null, "参考图画面相似");
            }
        }, current, pageSize, spaceId, loginUser);
    }

    private Page<PictureMatchVO> searchWithPermission(CandidateProvider provider, int current,
                                                      int pageSize, Long spaceId, User loginUser) {
        int need = (int) Math.min(Integer.MAX_VALUE, (long) current * pageSize);
        int multiplier = Math.max(1, vectorProperties.getCandidateMultiplier());
        int maxLimit = Math.max(pageSize, vectorProperties.getMaxCandidateLimit());
        int limit = Math.min(maxLimit, Math.max(pageSize, multiplySafely(need, multiplier)));
        LinkedHashMap<Long, PictureVectorCandidate> candidates = new LinkedHashMap<>();
        List<PictureMatchVO> matches = Collections.emptyList();

        for (int round = 0; round < MAX_EXPANSION_ROUNDS; round++) {
            List<PictureVectorCandidate> batch = provider.search(limit);
            if (CollUtil.isNotEmpty(batch)) {
                for (PictureVectorCandidate candidate : batch) {
                    if (candidate != null && candidate.getPictureId() != null
                            && !candidates.containsKey(candidate.getPictureId())) {
                        candidates.put(candidate.getPictureId(), candidate);
                    }
                }
            }
            matches = resolveMatches(new ArrayList<>(candidates.values()), spaceId, loginUser);
            if (matches.size() >= need || batch == null || batch.size() < limit || limit >= maxLimit) {
                break;
            }
            int nextLimit = Math.min(maxLimit, multiplySafely(limit, 2));
            if (nextLimit <= limit) {
                break;
            }
            limit = nextLimit;
        }
        return PictureMatchPageFactory.toPage(matches, current, pageSize);
    }

    private List<PictureMatchVO> resolveMatches(List<PictureVectorCandidate> candidates, Long spaceId,
                                                 User loginUser) {
        if (CollUtil.isEmpty(candidates)) {
            return Collections.emptyList();
        }
        List<Long> ids = new ArrayList<>();
        for (PictureVectorCandidate candidate : candidates) {
            if (candidate.getPictureId() != null && !ids.contains(candidate.getPictureId())) {
                ids.add(candidate.getPictureId());
            }
        }
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<Picture> pictures = pictureService.listByIds(ids);
        Map<Long, Picture> pictureMap = new LinkedHashMap<>();
        for (Picture picture : pictures) {
            if (PicturePublicationRules.isPublished(picture) && (spaceId == null || Objects.equals(spaceId, picture.getSpaceId()))) {
                pictureMap.put(picture.getId(), picture);
            }
        }
        List<Picture> publishedPictures = new ArrayList<>(pictureMap.values());
        List<Picture> visiblePictures = picturePermissionService.filterViewable(publishedPictures, loginUser);
        Set<Long> visibleIds = new LinkedHashSet<>();
        for (Picture picture : visiblePictures) {
            visibleIds.add(picture.getId());
        }
        Map<Long, User> userMap = pictureVOAssembler.loadUsers(visiblePictures);
        List<PictureMatchVO> result = new ArrayList<>();
        for (PictureVectorCandidate candidate : candidates) {
            Picture picture = pictureMap.get(candidate.getPictureId());
            if (picture != null && visibleIds.contains(picture.getId())) {
                result.add(toMatchVO(picture, userMap, candidate.getScore(), candidate.getMatchReason()));
            }
        }
        return result;
    }

    private RankedPicture rankPicture(Picture picture, List<String> terms) {
        if (terms.isEmpty()) {
            return new RankedPicture(picture, 0, "图库精选");
        }
        String name = safe(picture.getName());
        String introduction = safe(picture.getIntroduction());
        String category = safe(picture.getCategory());
        List<String> tags = parseTags(picture.getTags());
        int matchedTerms = 0;
        int exactName = 0;
        int tagHits = 0;
        int categoryHits = 0;
        int nameHits = 0;
        int introductionHits = 0;
        Set<String> reasons = new LinkedHashSet<>();

        for (String term : terms) {
            String lowerTerm = term.toLowerCase(Locale.ROOT);
            boolean matched = false;
            if (name.equalsIgnoreCase(term)) {
                exactName++;
                reasons.add("名称完全匹配");
                matched = true;
                nameHits++;
            } else if (name.toLowerCase(Locale.ROOT).contains(lowerTerm)) {
                nameHits++;
                reasons.add("名称包含");
                matched = true;
            }
            boolean tagMatched = false;
            for (String tag : tags) {
                if (tag.equalsIgnoreCase(term)) {
                    tagMatched = true;
                    matchesTags(reasons);
                    break;
                }
                if (tag.toLowerCase(Locale.ROOT).contains(lowerTerm)) {
                    tagMatched = true;
                    matchesTags(reasons);
                    break;
                }
            }
            if (tagMatched) {
                tagHits++;
                matched = true;
            }
            if (category.equalsIgnoreCase(term) || category.toLowerCase(Locale.ROOT).contains(lowerTerm)) {
                categoryHits++;
                reasons.add("分类命中");
                matched = true;
            }
            if (introduction.toLowerCase(Locale.ROOT).contains(lowerTerm)) {
                introductionHits++;
                reasons.add("简介包含");
                matched = true;
            }
            if (matched) {
                matchedTerms++;
            }
        }
        if (matchedTerms == 0) {
            return null;
        }
        int score = matchedTerms * 10000 + exactName * 3000 + tagHits * 1500
                + categoryHits * 1000 + nameHits * 500 + introductionHits * 100;
        String reason = reasons.isEmpty() ? "关键词命中" : String.join("、", reasons);
        return new RankedPicture(picture, score, reason);
    }

    private void matchesTags(Set<String> reasons) {
        reasons.add("标签命中");
    }

    private List<String> parseTags(String tags) {
        if (StrUtil.isBlank(tags)) {
            return new ArrayList<>();
        }
        try {
            List<String> parsed = JSONUtil.toList(tags, String.class);
            return parsed == null ? new ArrayList<>() : parsed;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<String> splitTerms(String text) {
        String[] parts = text.trim().split("\\s+");
        List<String> terms = new ArrayList<>();
        for (String part : parts) {
            if (StrUtil.isNotBlank(part) && !terms.contains(part.trim())) {
                terms.add(part.trim());
            }
            if (terms.size() >= 20) {
                break;
            }
        }
        return terms;
    }

    private Page<PictureMatchVO> toRankedPage(List<RankedPicture> ranked, Map<Long, User> userMap,
                                               int current, int pageSize) {
        Page<PictureMatchVO> page = new Page<>(current, pageSize, ranked.size());
        long fromLong = (long) (current - 1) * pageSize;
        if (fromLong >= ranked.size()) {
            page.setRecords(Collections.emptyList());
            return page;
        }
        int from = (int) fromLong;
        int to = (int) Math.min((long) ranked.size(), fromLong + pageSize);
        List<PictureMatchVO> records = new ArrayList<>(to - from);
        for (int i = from; i < to; i++) {
            RankedPicture item = ranked.get(i);
            records.add(toMatchVO(item.picture, userMap, (double) item.score, item.matchReason));
        }
        page.setRecords(records);
        return page;
    }
    private PictureMatchVO toMatchVO(Picture picture, Map<Long, User> userMap,
                                     Double score, String matchReason) {
        PictureVO pictureVO = pictureVOAssembler.toVO(picture, userMap);
        PictureMatchVO vo = new PictureMatchVO();
        vo.setPicture(pictureVO);
        vo.setScore(score);
        vo.setMatchReason(matchReason);
        return vo;
    }

    private String firstNotBlank(String first, String second) {
        return StrUtil.isNotBlank(first) ? first : second;
    }

    private int multiplySafely(int value, int multiplier) {
        long result = (long) value * Math.max(1, multiplier);
        return (int) Math.min(Integer.MAX_VALUE, result);
    }

    private long defaultLong(Long value) {
        return value == null ? 0L : value.longValue();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private void ensureVectorReady() {
        if (!pictureVectorService.isReady()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "pgvector 向量索引未启用");
        }
    }

    private interface CandidateProvider {
        List<PictureVectorCandidate> search(int limit);
    }

    private static class RankedPicture {
        private final Picture picture;
        private final int score;
        private final String matchReason;

        private RankedPicture(Picture picture, int score, String matchReason) {
            this.picture = picture;
            this.score = score;
            this.matchReason = matchReason;
        }
    }
}
