package com.RQ.tuyunthinktank.graph;

import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.graph.dto.GraphExploreRequest;
import com.RQ.tuyunthinktank.graph.dto.GraphRetryRequest;
import com.RQ.tuyunthinktank.graph.dto.GraphSearchRequest;
import com.RQ.tuyunthinktank.graph.vo.GraphExploreVO;
import com.RQ.tuyunthinktank.graph.vo.GraphPictureMatchVO;
import com.RQ.tuyunthinktank.graph.vo.GraphRecommendationVO;
import com.RQ.tuyunthinktank.graph.vo.GraphRetryResultVO;
import com.RQ.tuyunthinktank.graph.vo.GraphSearchResultVO;
import com.RQ.tuyunthinktank.graph.vo.GraphSyncStatusVO;
import com.RQ.tuyunthinktank.graph.vo.GraphTagCountVO;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.Resource;
import java.text.Normalizer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * description: 四期 Neo4j 图谱同步、主题推荐、标签探索和属性检索服务
 *
 * <p>Neo4j 是派生索引，MySQL 始终是图片内容、发布状态和权限的唯一真相源。
 * 所有图谱查询结果都必须回到 MySQL 做发布状态和权限过滤。</p>
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Slf4j
@Service
public class PictureGraphService {

    private static final int MAX_SCAN_CANDIDATES = 5000;
    private static final int MAX_STATUS_RECORDS = 10000;
    private static final int MAX_TAGS = 20;
    private static final int MAX_TAG_LENGTH = 32;
    private static final int MAX_CATEGORY_LENGTH = 64;
    private static final int MAX_PAGE_SIZE = 50;
    private static final int MAX_SEARCH_LIMIT = 100;
    private static final int MAX_RETRY_COUNT = 100;
    private static final int PICTURE_BATCH_SIZE = 500;
    private static final int RELATED_LABEL_LIMIT = 30;

    private static final String STATUS_PROCESSING = "PROCESSING";
    private static final String STATUS_SUCCESS = "SUCCESS";
    private static final String STATUS_FAILED = "FAILED";
    private static final String STATUS_PENDING = "PENDING";

    private static final String UPSERT_PICTURE_CYPHER =
            "MERGE (p:Picture {id: $pictureId}) "
                    + "WITH p WHERE coalesce(p.revision, -1) <= $revision "
                    + "SET p.revision = $revision, p.published = $published, "
                    + "p.spaceId = $spaceId, p.ownerId = $ownerId, "
                    + "p.width = $width, p.height = $height, p.orientation = $orientation, "
                    + "p.name = $name, p.updatedAt = $updatedAt";

    private static final String DELETE_RELATIONSHIPS_CYPHER =
            "MATCH (p:Picture {id: $pictureId}) "
                    + "WHERE coalesce(p.revision, -1) <= $revision "
                    + "MATCH (p)-[r:HAS_TAG|IN_CATEGORY]->() DELETE r";

    private static final String MERGE_TAGS_CYPHER =
            "UNWIND $tags AS item "
                    + "MATCH (p:Picture {id: $pictureId}) "
                    + "WHERE coalesce(p.revision, -1) <= $revision "
                    + "MERGE (tag:Tag {key: item.key}) "
                    + "ON CREATE SET tag.name = item.name "
                    + "ON MATCH SET tag.name = item.name "
                    + "MERGE (p)-[:HAS_TAG]->(tag)";

    private static final String MERGE_CATEGORIES_CYPHER =
            "UNWIND $categories AS item "
                    + "MATCH (p:Picture {id: $pictureId}) "
                    + "WHERE coalesce(p.revision, -1) <= $revision "
                    + "MERGE (category:Category {key: item.key}) "
                    + "ON CREATE SET category.name = item.name "
                    + "ON MATCH SET category.name = item.name "
                    + "MERGE (p)-[:IN_CATEGORY]->(category)";

    private static final String DELETE_PICTURE_CYPHER =
            "MATCH (p:Picture {id: $pictureId}) DETACH DELETE p";

    private static final String RECOMMEND_CYPHER =
            "MATCH (source:Picture {id: $pictureId, published: true}) "
                    + "MATCH (source)-[:HAS_TAG]->(sourceTag:Tag) "
                    + "WITH source, [tag IN collect(DISTINCT sourceTag.name) WHERE NOT tag IN $genericTags] AS sourceTags "
                    + "WHERE size(sourceTags) > 0 "
                    + "MATCH (source)-[:HAS_TAG]->(sharedTag:Tag)<-[:HAS_TAG]-(candidate:Picture) "
                    + "WHERE candidate.published = true AND candidate.id <> $pictureId "
                    + "WITH source, sourceTags, candidate, [tag IN collect(DISTINCT sharedTag.name) WHERE NOT tag IN $genericTags] AS sharedTags "
                    + "WHERE size(sharedTags) > 0 "
                    + "OPTIONAL MATCH (source)-[:IN_CATEGORY]->(sharedCategory:Category)"
                    + "<-[:IN_CATEGORY]-(candidate) "
                    + "WITH source, sourceTags, candidate, sharedTags, "
                    + "collect(DISTINCT sharedCategory.name) AS sharedCategories "
                    + "WITH source, candidate, sharedTags, sharedCategories, "
                    + "size(sourceTags) AS sourceTagCount, size(sharedTags) AS sharedTagCount, "
                    + "size(sharedCategories) AS sharedCategoryCount, "
                    + "CASE WHEN size(sharedTags) = size(sourceTags) THEN 1 ELSE 0 END AS sameTagSet, "
                    + "CASE WHEN source.orientation = candidate.orientation THEN 0 ELSE 1 END AS orientationPenalty "
                    + "RETURN candidate.id AS pictureId, "
                    + "CASE WHEN sharedTagCount * 20 + sharedCategoryCount * 3 > 99 "
                    + "THEN 99 ELSE sharedTagCount * 20 + sharedCategoryCount * 3 END AS score, "
                    + "sharedTags, sharedCategories "
                    + "ORDER BY sameTagSet DESC, sharedTagCount DESC, sharedCategoryCount DESC, "
                    + "orientationPenalty ASC, candidate.updatedAt DESC LIMIT $limit";

    private static final List<String> GENERIC_TAGS = List.of("艺术", "高清", "热门", "背景", "模板", "素材", "生活", "设计", "广告", "摄影", "图片");

    private static final String EXPLORE_CANDIDATE_CYPHER =
            "MATCH (p:Picture {published: true}) "
                    + "WHERE ($spaceId IS NULL OR p.spaceId = $spaceId) "
                    + "AND all(tagKey IN $tagKeys WHERE "
                    + "tagKey IN [(p)-[:HAS_TAG]->(tag:Tag) | tag.key]) "
                    + "AND ($categoryKey IS NULL OR $categoryKey IN "
                    + "[(p)-[:IN_CATEGORY]->(category:Category) | category.key]) "
                    + "AND ($orientation IS NULL OR p.orientation = $orientation) "
                    + "RETURN p.id AS pictureId ORDER BY p.updatedAt DESC LIMIT $limit";

    private static final String RELATED_TAGS_CYPHER =
            "MATCH (p:Picture) WHERE p.id IN $pictureIds "
                    + "MATCH (p)-[:HAS_TAG]->(tag:Tag) "
                    + "RETURN tag.key AS key, tag.name AS name, count(DISTINCT p) AS pictureCount "
                    + "ORDER BY pictureCount DESC, tag.name ASC LIMIT $limit";

    private static final String RELATED_CATEGORIES_CYPHER =
            "MATCH (p:Picture) WHERE p.id IN $pictureIds "
                    + "MATCH (p)-[:IN_CATEGORY]->(category:Category) "
                    + "RETURN category.key AS key, category.name AS name, count(DISTINCT p) AS pictureCount "
                    + "ORDER BY pictureCount DESC, category.name ASC LIMIT $limit";

    /**
     * 图片主库服务
     */
    @Resource
    private PictureService pictureService;

    /**
     * MySQL 最终权限过滤服务
     */
    @Resource
    private PicturePermissionService picturePermissionService;

    /**
     * 用户角色服务
     */
    @Resource
    private UserService userService;

    /**
     * Neo4j HTTP 客户端
     */
    @Resource
    private Neo4jHttpClient neo4jHttpClient;

    /**
     * 图谱同步状态仓储
     */
    @Resource
    private GraphSyncRepository graphSyncRepository;

    /**
     * name: 同步单张图片图谱
     * description: 已发布图片执行幂等 upsert，草稿、退回、拒绝和删除只清理图节点
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param picture 图片信息
     */
    public void syncPicture(Picture picture) {
        ThrowUtils.throwIf(picture == null || picture.getId() == null, ErrorCode.PARAMS_ERROR, "图片不能为空");
        if (!neo4jHttpClient.isEnabled()) {
            log.info("图谱功能未启用，跳过图片同步，pictureId={}", picture.getId());
            return;
        }
        Long pictureId = picture.getId();
        int revision = defaultRevision(picture.getRevision());
        try {
            graphSyncRepository.markProcessing(pictureId, revision);
            if (!isPublished(picture)) {
                neo4jHttpClient.execute(DELETE_PICTURE_CYPHER, pictureIdParameters(pictureId));
                graphSyncRepository.markSuccess(pictureId, revision);
                return;
            }
            syncPublishedPicture(picture, revision);
            graphSyncRepository.markSuccess(pictureId, revision);
            log.info("图片图谱同步成功，pictureId={}，revision={}", pictureId, revision);
        } catch (RuntimeException e) {
            recordFailedStatus(pictureId, revision, e);
            if (e instanceof PictureGraphException) {
                throw e;
            }
            throw new PictureGraphException("图片图谱同步失败，pictureId=" + pictureId, e);
        }
    }

    /**
     * name: 删除图片图节点
     * description: 从 Neo4j 中删除图片及其全部关系，重复执行结果不变
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param pictureId 图片 ID
     */
    public void removePicture(Long pictureId) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        if (!neo4jHttpClient.isEnabled()) {
            log.info("图谱功能未启用，跳过图片节点删除，pictureId={}", pictureId);
            return;
        }
        try {
            graphSyncRepository.markProcessing(pictureId, 0);
            neo4jHttpClient.execute(DELETE_PICTURE_CYPHER, pictureIdParameters(pictureId));
            graphSyncRepository.markRemoved(pictureId);
            log.info("图片图节点删除成功，pictureId={}", pictureId);
        } catch (RuntimeException e) {
            recordFailedStatus(pictureId, 0, e);
            if (e instanceof PictureGraphException) {
                throw e;
            }
            throw new PictureGraphException("图片图节点删除失败，pictureId=" + pictureId, e);
        }
    }

    /**
     * name: 查询主题相关图片
     * description: 按共同标签和分类推荐图片，并在返回前完成 MySQL 可见性过滤
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param pictureId 源图片 ID
     * @param limit 返回数量
     * @param loginUser 当前用户，游客可为空
     * @return {@link GraphRecommendationVO}
     */
    public GraphRecommendationVO recommend(Long pictureId, int limit, User loginUser) {
        assertGraphEnabled();
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        validateLimit(limit);
        Picture source = pictureService.getById(pictureId);
        ThrowUtils.throwIf(source == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        ThrowUtils.throwIf(!isPublished(source), ErrorCode.NOT_FOUND_ERROR, "图片尚未发布");
        picturePermissionService.assertCanView(source, loginUser);

        int scanLimit = Math.min(MAX_SCAN_CANDIDATES, Math.max(200, limit * 20));
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("pictureId", String.valueOf(pictureId));
        parameters.put("limit", scanLimit);
        parameters.put("genericTags", GENERIC_TAGS);
        List<Map<String, Object>> rows = neo4jHttpClient.execute(RECOMMEND_CYPHER, parameters);
        List<GraphCandidate> candidates = toCandidates(rows).stream()
                // Cypher 已经只允许有共同主题标签的候选；这里再做一次防御性过滤，
                // 避免旧版本查询结果或异常数据把“仅共同分类”或泛化标签带进来。
                .filter(candidate -> candidate.getSharedTags() != null
                        && candidate.getSharedTags().stream().anyMatch(tag -> !GENERIC_TAGS.contains(tag)))
                .peek(candidate -> candidate.setSharedTags(candidate.getSharedTags().stream()
                        .filter(tag -> !GENERIC_TAGS.contains(tag))
                        .collect(Collectors.toList())))
                .collect(Collectors.toList());
        List<Long> candidateIds = candidates.stream().map(GraphCandidate::getPictureId).collect(Collectors.toList());
        List<Picture> visiblePictures = loadViewablePictures(candidateIds, loginUser);
        Map<Long, Picture> visiblePictureMap = visiblePictures.stream()
                .collect(Collectors.toMap(Picture::getId, Function.identity(), (left, right) -> left));
        Map<Long, PictureVO> pictureVOMap = toPictureVOMap(visiblePictures);

        List<GraphPictureMatchVO> records = new ArrayList<>();
        for (GraphCandidate candidate : candidates) {
            Picture picture = visiblePictureMap.get(candidate.getPictureId());
            if (picture == null) {
                continue;
            }
            GraphPictureMatchVO match = buildMatch(pictureVOMap.get(picture.getId()), candidate.getSharedTags(),
                    candidate.getSharedCategories(), candidate.getScore());
            match.setReason(buildRecommendationReason(candidate.getSharedTags()));
            records.add(match);
            if (records.size() >= limit) {
                break;
            }
        }
        GraphRecommendationVO result = new GraphRecommendationVO();
        result.setRecords(records);
        result.setMessage(records.isEmpty() ? "暂时没有找到具有相同主题标签的作品" : "已找到具有相同主题标签的作品");
        return result;
    }

    /**
     * name: 标签和分类连续探索
     * description: 先取图数据库候选，再用 MySQL 批量过滤权限，最后仅对可见图片统计关联标签和分类
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param request 探索条件
     * @param loginUser 当前用户，游客可为空
     * @return {@link GraphExploreVO}
     */
    public GraphExploreVO explore(GraphExploreRequest request, User loginUser) {
        assertGraphEnabled();
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "探索条件不能为空");
        validatePage(request.getCurrent(), request.getPageSize());
        assertSpaceAccessible(request.getSpaceId(), loginUser);

        List<GraphLabel> tags = normalizeLabels(request.getTags(), MAX_TAGS, MAX_TAG_LENGTH, "标签");
        GraphLabel category = normalizeSingleLabel(request.getCategory(), MAX_CATEGORY_LENGTH, "分类");
        String orientation = normalizeOrientation(request.getOrientation());

        Map<String, Object> parameters = buildExploreParameters(tags, category, orientation, request.getSpaceId(),
                MAX_SCAN_CANDIDATES);
        List<Map<String, Object>> rows = neo4jHttpClient.execute(EXPLORE_CANDIDATE_CYPHER, parameters);
        List<Long> candidateIds = toPictureIds(rows);
        List<Picture> visiblePictures = loadViewablePictures(candidateIds, loginUser);
        Map<Long, PictureVO> pictureVOMap = toPictureVOMap(visiblePictures);

        List<GraphPictureMatchVO> allMatches = new ArrayList<>();
        List<String> reasonTags = tags.stream().map(GraphLabel::getName).collect(Collectors.toList());
        List<String> reasonCategories = category == null
                ? Collections.<String>emptyList() : Collections.singletonList(category.getName());
        for (Picture picture : visiblePictures) {
            GraphPictureMatchVO match = buildMatch(pictureVOMap.get(picture.getId()), reasonTags,
                    reasonCategories, reasonTags.size() + reasonCategories.size());
            match.setReason(buildExploreReason(reasonTags, reasonCategories, orientation));
            allMatches.add(match);
        }

        int fromIndex = (int) Math.min((long) (request.getCurrent() - 1) * request.getPageSize(), allMatches.size());
        int toIndex = Math.min(fromIndex + request.getPageSize(), allMatches.size());
        List<GraphPictureMatchVO> pageRecords = new ArrayList<>(allMatches.subList(fromIndex, toIndex));
        List<Long> visibleIds = visiblePictures.stream().map(Picture::getId).collect(Collectors.toList());

        GraphExploreVO result = new GraphExploreVO();
        result.setRecords(pageRecords);
        result.setCurrent(request.getCurrent());
        result.setPageSize(request.getPageSize());
        result.setTotal(allMatches.size());
        result.setRelatedTags(queryRelatedLabels(RELATED_TAGS_CYPHER, visibleIds, "TAG"));
        result.setRelatedCategories(queryRelatedLabels(RELATED_CATEGORIES_CYPHER, visibleIds, "CATEGORY"));
        result.setTruncated(candidateIds.size() >= MAX_SCAN_CANDIDATES);
        result.setMessage(allMatches.isEmpty()
                ? "没有符合标签、分类、方向和空间条件的可见图片"
                : "已返回当前账号可见的匹配图片");
        return result;
    }

    /**
     * name: 按图属性检索图片
     * description: 为后续 Agent 工具提供标签、分类、画幅和空间筛选能力，最终仍由 MySQL 过滤权限
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param request 检索条件
     * @param loginUser 当前用户，游客可为空
     * @return {@link GraphSearchResultVO}
     */
    public GraphSearchResultVO searchByAttributes(GraphSearchRequest request, User loginUser) {
        assertGraphEnabled();
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "检索条件不能为空");
        validateLimit(request.getLimit());
        assertSpaceAccessible(request.getSpaceId(), loginUser);

        List<GraphLabel> tags = normalizeLabels(request.getTags(), MAX_TAGS, MAX_TAG_LENGTH, "标签");
        GraphLabel category = normalizeSingleLabel(request.getCategory(), MAX_CATEGORY_LENGTH, "分类");
        String orientation = normalizeOrientation(request.getOrientation());
        int scanLimit = Math.min(MAX_SCAN_CANDIDATES, Math.max(200, request.getLimit() * 20));

        Map<String, Object> parameters = buildExploreParameters(tags, category, orientation, request.getSpaceId(),
                scanLimit);
        List<Map<String, Object>> rows = neo4jHttpClient.execute(EXPLORE_CANDIDATE_CYPHER, parameters);
        List<Long> candidateIds = toPictureIds(rows);
        List<Picture> visiblePictures = loadViewablePictures(candidateIds, loginUser);
        Map<Long, PictureVO> pictureVOMap = toPictureVOMap(visiblePictures);

        List<String> reasonTags = tags.stream().map(GraphLabel::getName).collect(Collectors.toList());
        List<String> reasonCategories = category == null
                ? Collections.<String>emptyList() : Collections.singletonList(category.getName());
        List<GraphPictureMatchVO> records = new ArrayList<>();
        for (Picture picture : visiblePictures) {
            GraphPictureMatchVO match = buildMatch(pictureVOMap.get(picture.getId()), reasonTags,
                    reasonCategories, reasonTags.size() + reasonCategories.size());
            match.setReason(buildExploreReason(reasonTags, reasonCategories, orientation));
            records.add(match);
            if (records.size() >= request.getLimit()) {
                break;
            }
        }

        GraphSearchResultVO result = new GraphSearchResultVO();
        result.setRecords(records);
        result.setTotal(records.size());
        result.setTruncated(candidateIds.size() >= scanLimit);
        result.setMessage(records.isEmpty()
                ? "没有同时满足标签、分类、画幅和空间条件的可见图片"
                : "已返回同时满足全部条件的可见图片");
        return result;
    }

    /**
     * name: 查询图谱同步状态
     * description: 管理员按状态和空间筛选图片图谱同步情况
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param status 状态筛选
     * @param spaceId 空间筛选
     * @param current 当前页
     * @param pageSize 每页数量
     * @return {@link Page<GraphSyncStatusVO>}
     */
    public Page<GraphSyncStatusVO> listSyncStatus(String status, Long spaceId, long current, long pageSize) {
        return listSyncStatus(status, spaceId, null, current, pageSize);
    }

    /**
     * name: 查询图谱同步状态并支持关键词
     * description: 兼容管理页按图片名称或 ID 搜索，并继续使用 MySQL 权限之外的管理员视图
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param status 状态筛选
     * @param spaceId 空间筛选
     * @param searchText 图片名称或 ID 关键词
     * @param current 当前页
     * @param pageSize 每页数量
     * @return {@link Page<GraphSyncStatusVO>}
     */
    public Page<GraphSyncStatusVO> listSyncStatus(String status, Long spaceId, String searchText,
                                                  long current, long pageSize) {
        validatePage(current, (int) pageSize);
        String normalizedStatus = normalizeStatus(status);
        List<GraphSyncRecord> records = graphSyncRepository.list(normalizedStatus, MAX_STATUS_RECORDS);
        List<Long> pictureIds = records.stream().map(GraphSyncRecord::getPictureId).collect(Collectors.toList());
        Map<Long, Picture> pictureMap = loadPicturesByIds(pictureIds).stream()
                .collect(Collectors.toMap(Picture::getId, Function.identity(), (left, right) -> left));
        Map<Long, PictureVO> pictureVOMap = toPictureVOMap(new ArrayList<>(pictureMap.values()));

        List<GraphSyncStatusVO> filtered = new ArrayList<>();
        for (GraphSyncRecord record : records) {
            Picture picture = pictureMap.get(record.getPictureId());
            if (picture == null) {
                // 已删除素材的图谱清理记录保留在任务表用于审计，不进入当前资产同步视图。
                continue;
            }
            if (spaceId != null && !Objects.equals(spaceId, picture.getSpaceId())) {
                continue;
            }
            if (!matchesSearchText(picture, record.getPictureId(), searchText)) {
                continue;
            }
            GraphSyncStatusVO vo = new GraphSyncStatusVO();
            vo.setPictureId(record.getPictureId());
            vo.setPictureName(picture == null ? null : picture.getName());
            vo.setSpaceId(picture == null ? null : picture.getSpaceId());
            vo.setPicture(picture == null ? null : pictureVOMap.get(picture.getId()));
            vo.setDesiredRevision(record.getDesiredRevision());
            vo.setProcessedRevision(record.getProcessedRevision());
            vo.setStatus(record.getStatus());
            vo.setStatusText(statusText(record.getStatus()));
            vo.setErrorMessage(record.getErrorMessage());
            vo.setUpdateTime(record.getUpdateTime());
            int currentRevision = picture == null ? defaultRevision(record.getDesiredRevision())
                    : defaultRevision(picture.getRevision());
            vo.setStale(picture == null
                    ? !STATUS_SUCCESS.equals(record.getStatus())
                    : !STATUS_SUCCESS.equals(record.getStatus())
                    || !Objects.equals(currentRevision, defaultRevision(record.getProcessedRevision())));
            List<String> tags = picture == null ? Collections.<String>emptyList() : parseTags(picture.getTags());
            vo.setRevision(currentRevision);
            vo.setTags(tags);
            vo.setCategory(picture == null ? null : picture.getCategory());
            vo.setRelationCount(tags.size()
                    + (picture != null && StringUtils.hasText(picture.getCategory()) ? 1 : 0));
            vo.setError(record.getErrorMessage());
            vo.setUpdatedAt(record.getUpdateTime());
            vo.setUpdatedTime(record.getUpdateTime());
            filtered.add(vo);
        }

        int fromIndex = (int) Math.min((long) (current - 1) * pageSize, filtered.size());
        int toIndex = Math.min(fromIndex + (int) pageSize, filtered.size());
        Page<GraphSyncStatusVO> result = new Page<>(current, pageSize, filtered.size());
        result.setRecords(new ArrayList<>(filtered.subList(fromIndex, toIndex)));
        return result;
    }

    /**
     * name: 重试图谱同步
     * description: 按图片 ID 或失败任务批量重试，单张失败不会中断其他图片
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param request 重试请求
     * @return {@link GraphRetryResultVO}
     */
    public GraphRetryResultVO retry(GraphRetryRequest request) {
        assertGraphEnabled();
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "重试请求不能为空");
        List<Long> pictureIds = normalizePictureIds(request.getPictureIds());
        if (pictureIds.isEmpty() && Boolean.TRUE.equals(request.getRetryFailed())) {
            int limit = request.getLimit() <= 0 ? 50 : Math.min(request.getLimit(), MAX_RETRY_COUNT);
            pictureIds = graphSyncRepository.listFailedPictureIds(limit);
        }
        ThrowUtils.throwIf(pictureIds.isEmpty(), ErrorCode.PARAMS_ERROR, "请指定图片或勾选重试失败任务");
        ThrowUtils.throwIf(pictureIds.size() > MAX_RETRY_COUNT, ErrorCode.PARAMS_ERROR,
                "单次最多重试 " + MAX_RETRY_COUNT + " 张图片");
        return retryPictureIds(pictureIds);
    }

    /**
     * name: 重试全部失败图谱任务
     * description: 供定时任务或后续管理入口复用的基础方法
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param limit 最大重试数量
     * @return {@link GraphRetryResultVO}
     */
    public GraphRetryResultVO retryFailed(int limit) {
        assertGraphEnabled();
        int safeLimit = limit <= 0 ? 50 : Math.min(limit, MAX_RETRY_COUNT);
        List<Long> pictureIds = graphSyncRepository.listFailedPictureIds(safeLimit);
        if (pictureIds.isEmpty()) {
            GraphRetryResultVO empty = new GraphRetryResultVO();
            empty.setRequested(0);
            empty.setSuccessCount(0);
            empty.setFailedCount(0);
            empty.setFailedPictureIds(Collections.<Long>emptyList());
            empty.setErrors(Collections.<String>emptyList());
            empty.setMessage("没有待重试的图谱同步任务");
            return empty;
        }
        return retryPictureIds(pictureIds);
    }

    /**
     * name: 补齐当前已发布图片的图谱
     * description: 管理页按固定上限重算已发布图片，单张失败不会中断其余图片
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param limit 最大处理数量
     * @return {@link GraphRetryResultVO}
     */
    public GraphRetryResultVO rebuildPublished(int limit) {
        assertGraphEnabled();
        int safeLimit = limit <= 0 ? 5000 : Math.min(limit, MAX_SCAN_CANDIDATES);
        List<Picture> pictures = pictureService.lambdaQuery()
                .eq(Picture::getReviewStatus, PictureReviewStatusEnum.PASS.getValue())
                .and(wrapper -> wrapper.eq(Picture::getIsDraft, 0).or().isNull(Picture::getIsDraft))
                .last("LIMIT " + safeLimit)
                .list();
        if (pictures.isEmpty()) {
            GraphRetryResultVO empty = new GraphRetryResultVO();
            empty.setRequested(0);
            empty.setSuccessCount(0);
            empty.setFailedCount(0);
            empty.setFailedPictureIds(Collections.<Long>emptyList());
            empty.setErrors(Collections.<String>emptyList());
            empty.setMessage("没有需要补齐的已发布图片");
            return empty;
        }
        List<Long> pictureIds = pictures.stream().map(Picture::getId).collect(Collectors.toList());
        return retryPictureIds(pictureIds);
    }

    private boolean matchesSearchText(Picture picture, Long pictureId, String searchText) {
        String keyword = trimToNull(searchText);
        if (keyword == null) {
            return true;
        }
        String lowered = keyword.toLowerCase(Locale.ROOT);
        if (pictureId != null && String.valueOf(pictureId).contains(keyword)) {
            return true;
        }
        return picture != null && picture.getName() != null
                && picture.getName().toLowerCase(Locale.ROOT).contains(lowered);
    }

    private void syncPublishedPicture(Picture picture, int revision) {
        List<GraphLabel> tags = normalizeLabels(
                parseTags(picture.getTags()), MAX_TAGS, MAX_TAG_LENGTH, "标签");
        GraphLabel category = normalizeSingleLabel(picture.getCategory(), MAX_CATEGORY_LENGTH, "分类");
        String orientation = resolveOrientation(picture.getPicWidth(), picture.getPicHeight());

        Map<String, Object> pictureParameters = new LinkedHashMap<>();
        pictureParameters.put("pictureId", String.valueOf(picture.getId()));
        pictureParameters.put("revision", revision);
        pictureParameters.put("published", true);
        pictureParameters.put("spaceId", picture.getSpaceId() == null ? null : String.valueOf(picture.getSpaceId()));
        pictureParameters.put("ownerId", picture.getUserId() == null ? null : String.valueOf(picture.getUserId()));
        pictureParameters.put("width", picture.getPicWidth());
        pictureParameters.put("height", picture.getPicHeight());
        pictureParameters.put("orientation", orientation);
        pictureParameters.put("name", picture.getName());
        pictureParameters.put("updatedAt", toUpdatedAt(picture.getUpdateTime()));

        List<Map<String, Object>> tagItems = toLabelItems(tags);
        Map<String, Object> relationParameters = new LinkedHashMap<>();
        relationParameters.put("pictureId", String.valueOf(picture.getId()));
        relationParameters.put("revision", revision);
        relationParameters.put("tags", tagItems);
        relationParameters.put("categories", toLabelItems(category == null
                ? Collections.<GraphLabel>emptyList() : Collections.singletonList(category)));

        List<CypherStatement> statements = new ArrayList<>();
        statements.add(new CypherStatement(UPSERT_PICTURE_CYPHER, pictureParameters));
        statements.add(new CypherStatement(DELETE_RELATIONSHIPS_CYPHER, relationParameters));
        statements.add(new CypherStatement(MERGE_TAGS_CYPHER, relationParameters));
        statements.add(new CypherStatement(MERGE_CATEGORIES_CYPHER, relationParameters));
        neo4jHttpClient.executeTransaction(statements);
    }

    private Map<String, Object> buildExploreParameters(List<GraphLabel> tags, GraphLabel category,
                                                        String orientation, Long spaceId, int limit) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("tagKeys", tags.stream().map(GraphLabel::getKey).collect(Collectors.toList()));
        parameters.put("categoryKey", category == null ? null : category.getKey());
        parameters.put("orientation", orientation);
        parameters.put("spaceId", spaceId == null ? null : String.valueOf(spaceId));
        parameters.put("limit", limit);
        return parameters;
    }

    private List<GraphCandidate> toCandidates(List<Map<String, Object>> rows) {
        List<GraphCandidate> candidates = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            Long pictureId = toLong(row.get("pictureId"));
            if (pictureId == null) {
                continue;
            }
            GraphCandidate candidate = new GraphCandidate();
            candidate.setPictureId(pictureId);
            candidate.setScore(toInteger(row.get("score")));
            candidate.setSharedTags(toStringList(row.get("sharedTags")));
            candidate.setSharedCategories(toStringList(row.get("sharedCategories")));
            candidates.add(candidate);
        }
        return candidates;
    }

    private List<Long> toPictureIds(List<Map<String, Object>> rows) {
        Set<Long> pictureIds = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            Long pictureId = toLong(row.get("pictureId"));
            if (pictureId != null && pictureId > 0) {
                pictureIds.add(pictureId);
            }
        }
        return new ArrayList<>(pictureIds);
    }

    private List<Picture> loadViewablePictures(List<Long> pictureIds, User loginUser) {
        if (pictureIds == null || pictureIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, Picture> pictureMap = loadPicturesByIds(pictureIds).stream()
                .collect(Collectors.toMap(Picture::getId, Function.identity(), (left, right) -> left));
        List<Picture> orderedPublished = new ArrayList<>();
        for (Long pictureId : new LinkedHashSet<>(pictureIds)) {
            Picture picture = pictureMap.get(pictureId);
            if (picture != null && isPublished(picture)) {
                orderedPublished.add(picture);
            }
        }
        return picturePermissionService.filterViewable(orderedPublished, loginUser);
    }

    private List<Picture> loadPicturesByIds(List<Long> pictureIds) {
        if (pictureIds == null || pictureIds.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> uniqueIds = new LinkedHashSet<>(pictureIds);
        List<Picture> pictures = new ArrayList<>();
        List<Long> idList = new ArrayList<>(uniqueIds);
        for (int start = 0; start < idList.size(); start += PICTURE_BATCH_SIZE) {
            int end = Math.min(start + PICTURE_BATCH_SIZE, idList.size());
            pictures.addAll(pictureService.listByIds(idList.subList(start, end)));
        }
        return pictures;
    }

    private Map<Long, PictureVO> toPictureVOMap(List<Picture> pictures) {
        if (pictures == null || pictures.isEmpty()) {
            return Collections.emptyMap();
        }
        Page<Picture> picturePage = new Page<>(1, pictures.size(), pictures.size());
        picturePage.setRecords(pictures);
        Page<PictureVO> voPage = pictureService.getPictureVOPage(picturePage);
        return voPage.getRecords().stream()
                .collect(Collectors.toMap(PictureVO::getId, Function.identity(), (left, right) -> left));
    }

    private GraphPictureMatchVO buildMatch(PictureVO pictureVO, List<String> sharedTags,
                                           List<String> sharedCategories, Integer score) {
        GraphPictureMatchVO match = new GraphPictureMatchVO();
        match.setPicture(pictureVO);
        match.setSharedTags(sharedTags == null ? Collections.<String>emptyList() : sharedTags);
        match.setSharedCategories(sharedCategories == null
                ? Collections.<String>emptyList() : sharedCategories);
        match.setScore(score == null ? 0 : score);
        match.setReason(buildRelationReason(match.getSharedTags(), match.getSharedCategories()));
        return match;
    }

    private String buildRecommendationReason(List<String> sharedTags) {
        if (sharedTags == null || sharedTags.isEmpty()) {
            return "主题相关";
        }
        return "共同标签：" + String.join("、", sharedTags);
    }

    private String buildRelationReason(List<String> sharedTags, List<String> sharedCategories) {
        List<String> reasons = new ArrayList<>();
        if (sharedTags != null && !sharedTags.isEmpty()) {
            reasons.add("共同标签：" + String.join("、", sharedTags));
        }
        if (sharedCategories != null && !sharedCategories.isEmpty()) {
            reasons.add("共同分类：" + String.join("、", sharedCategories));
        }
        return reasons.isEmpty() ? "主题相关" : String.join("；", reasons);
    }

    private String buildExploreReason(List<String> tags, List<String> categories, String orientation) {
        List<String> reasons = new ArrayList<>();
        if (tags != null && !tags.isEmpty()) {
            reasons.add("匹配标签：" + String.join("、", tags));
        }
        if (categories != null && !categories.isEmpty()) {
            reasons.add("匹配分类：" + String.join("、", categories));
        }
        if (StringUtils.hasText(orientation)) {
            reasons.add("画幅：" + orientationText(orientation));
        }
        return reasons.isEmpty() ? "符合当前图谱筛选条件" : String.join("；", reasons);
    }

    private List<GraphTagCountVO> queryRelatedLabels(String cypher, List<Long> visibleIds, String type) {
        if (visibleIds == null || visibleIds.isEmpty()) {
            return Collections.emptyList();
        }
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("pictureIds", visibleIds.stream().map(String::valueOf).collect(Collectors.toList()));
        parameters.put("limit", RELATED_LABEL_LIMIT);
        List<Map<String, Object>> rows = neo4jHttpClient.execute(cypher, parameters);
        List<GraphTagCountVO> result = new ArrayList<>();
        for (Map<String, Object> row : rows) {
            GraphTagCountVO item = new GraphTagCountVO();
            item.setKey(toStringValue(row.get("key")));
            item.setName(toStringValue(row.get("name")));
            item.setCount(toLongValue(row.get("pictureCount")));
            item.setType(type);
            result.add(item);
        }
        return result;
    }

    private GraphRetryResultVO retryPictureIds(List<Long> pictureIds) {
        List<Long> failedPictureIds = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        int successCount = 0;
        for (Long pictureId : pictureIds) {
            try {
                Picture picture = pictureService.getById(pictureId);
                if (picture == null) {
                    removePicture(pictureId);
                } else {
                    syncPicture(picture);
                }
                successCount++;
            } catch (RuntimeException e) {
                failedPictureIds.add(pictureId);
                errors.add("图片 " + pictureId + "：" + safeErrorMessage(e));
                log.warn("图谱同步重试失败，pictureId={}", pictureId, e);
            }
        }
        GraphRetryResultVO result = new GraphRetryResultVO();
        result.setRequested(pictureIds.size());
        result.setSuccessCount(successCount);
        result.setFailedCount(failedPictureIds.size());
        result.setFailedPictureIds(failedPictureIds);
        result.setErrors(errors);
        result.setMessage(failedPictureIds.isEmpty()
                ? "图谱同步重试完成"
                : "图谱同步重试完成，部分图片仍然失败");
        return result;
    }

    private void assertSpaceAccessible(Long spaceId, User loginUser) {
        if (spaceId == null) {
            return;
        }
        ThrowUtils.throwIf(spaceId <= 0, ErrorCode.PARAMS_ERROR, "空间 ID 非法");
        if (userService.isAdmin(loginUser)) {
            return;
        }
        picturePermissionService.assertCanViewSpace(spaceId, loginUser);
    }

    private boolean isPublished(Picture picture) {
        if (picture == null || Integer.valueOf(1).equals(picture.getIsDelete())) {
            return false;
        }
        return !Integer.valueOf(1).equals(picture.getIsDraft())
                && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
    }

    private List<String> parseTags(String tagsJson) {
        if (!StringUtils.hasText(tagsJson)) {
            return Collections.emptyList();
        }
        try {
            List<String> tags = JSONUtil.toList(tagsJson, String.class);
            return tags == null ? Collections.<String>emptyList() : tags;
        } catch (RuntimeException e) {
            log.warn("图片标签 JSON 解析失败，将跳过标签关系，tags={}", tagsJson);
            return Collections.emptyList();
        }
    }

    private List<GraphLabel> normalizeLabels(List<String> values, int maxCount, int maxLength, String fieldName) {
        if (values == null || values.isEmpty()) {
            return Collections.emptyList();
        }
        LinkedHashMap<String, GraphLabel> labels = new LinkedHashMap<>();
        for (String value : values) {
            String trimmed = trimToNull(value);
            if (trimmed == null) {
                continue;
            }
            ThrowUtils.throwIf(trimmed.length() > maxLength, ErrorCode.PARAMS_ERROR,
                    fieldName + "长度不能超过 " + maxLength + " 个字符");
            String key = normalizeKey(trimmed);
            labels.putIfAbsent(key, new GraphLabel(key, trimmed));
            ThrowUtils.throwIf(labels.size() > maxCount, ErrorCode.PARAMS_ERROR,
                    fieldName + "数量不能超过 " + maxCount + " 个");
        }
        return new ArrayList<>(labels.values());
    }

    private GraphLabel normalizeSingleLabel(String value, int maxLength, String fieldName) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            return null;
        }
        ThrowUtils.throwIf(trimmed.length() > maxLength, ErrorCode.PARAMS_ERROR,
                fieldName + "长度不能超过 " + maxLength + " 个字符");
        return new GraphLabel(normalizeKey(trimmed), trimmed);
    }

    private String normalizeKey(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeOrientation(String orientation) {
        String value = trimToNull(orientation);
        if (value == null) {
            return null;
        }
        String normalized = value.toLowerCase(Locale.ROOT);
        if ("horizontal".equals(normalized) || "横图".equals(value) || "横向".equals(value)) {
            return "horizontal";
        }
        if ("vertical".equals(normalized) || "竖图".equals(value) || "纵向".equals(value)) {
            return "vertical";
        }
        if ("square".equals(normalized) || "方图".equals(value) || "正方形".equals(value)) {
            return "square";
        }
        throw new BusinessException(ErrorCode.PARAMS_ERROR, "画幅只能是 horizontal、vertical 或 square");
    }

    private String resolveOrientation(Integer width, Integer height) {
        if (width == null || height == null || width <= 0 || height <= 0) {
            return null;
        }
        double ratio = width.doubleValue() / height.doubleValue();
        if (ratio > 1.05D) {
            return "horizontal";
        }
        if (ratio < 0.95D) {
            return "vertical";
        }
        return "square";
    }

    private String orientationText(String orientation) {
        if ("horizontal".equals(orientation)) {
            return "横图";
        }
        if ("vertical".equals(orientation)) {
            return "竖图";
        }
        if ("square".equals(orientation)) {
            return "方图";
        }
        return orientation;
    }

    private void validateLimit(int limit) {
        ThrowUtils.throwIf(limit <= 0 || limit > MAX_SEARCH_LIMIT, ErrorCode.PARAMS_ERROR,
                "返回数量必须在 1 到 " + MAX_SEARCH_LIMIT + " 之间");
    }

    private void validatePage(long current, int pageSize) {
        ThrowUtils.throwIf(current <= 0, ErrorCode.PARAMS_ERROR, "页码必须大于 0");
        ThrowUtils.throwIf(pageSize <= 0 || pageSize > MAX_PAGE_SIZE, ErrorCode.PARAMS_ERROR,
                "每页数量必须在 1 到 " + MAX_PAGE_SIZE + " 之间");
    }

    private List<Long> normalizePictureIds(List<Long> pictureIds) {
        if (pictureIds == null || pictureIds.isEmpty()) {
            return Collections.emptyList();
        }
        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>();
        for (Long pictureId : pictureIds) {
            ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
            uniqueIds.add(pictureId);
        }
        return new ArrayList<>(uniqueIds);
    }

    private String normalizeStatus(String status) {
        String value = trimToNull(status);
        if (value == null) {
            return null;
        }
        String normalized = value.toUpperCase(Locale.ROOT);
        if (!STATUS_PENDING.equals(normalized) && !STATUS_PROCESSING.equals(normalized)
                && !STATUS_SUCCESS.equals(normalized) && !STATUS_FAILED.equals(normalized)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "同步状态不合法");
        }
        return normalized;
    }

    private String statusText(String status) {
        if (STATUS_PENDING.equals(status)) {
            return "待同步";
        }
        if (STATUS_PROCESSING.equals(status)) {
            return "同步中";
        }
        if (STATUS_SUCCESS.equals(status)) {
            return "已同步";
        }
        if (STATUS_FAILED.equals(status)) {
            return "同步失败";
        }
        return "未知状态";
    }

    private void assertGraphEnabled() {
        if (!neo4jHttpClient.isEnabled()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图谱功能未启用");
        }
    }

    private void recordFailedStatus(Long pictureId, int revision, RuntimeException exception) {
        try {
            graphSyncRepository.markFailed(pictureId, revision, safeErrorMessage(exception));
        } catch (RuntimeException statusException) {
            log.error("图谱同步失败状态写入失败，pictureId={}", pictureId, statusException);
        }
    }

    private String safeErrorMessage(RuntimeException exception) {
        if (exception == null) {
            return "未知错误";
        }
        return StringUtils.hasText(exception.getMessage()) ? exception.getMessage() : exception.getClass().getSimpleName();
    }

    private List<Map<String, Object>> toLabelItems(List<GraphLabel> labels) {
        List<Map<String, Object>> items = new ArrayList<>();
        for (GraphLabel label : labels) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("key", label.getKey());
            item.put("name", label.getName());
            items.add(item);
        }
        return items;
    }

    private Map<String, Object> pictureIdParameters(Long pictureId) {
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("pictureId", String.valueOf(pictureId));
        return parameters;
    }

    private String toUpdatedAt(Date updateTime) {
        return updateTime == null ? Instant.now().toString() : updateTime.toInstant().toString();
    }

    private String trimToNull(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        return value.trim();
    }

    private Integer defaultRevision(Integer revision) {
        return revision == null ? 0 : revision;
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.valueOf(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Long toLongValue(Object value) {
        Long result = toLong(value);
        return result == null ? 0L : result;
    }

    private Integer toInteger(Object value) {
        Long result = toLong(value);
        return result == null ? 0 : result.intValue();
    }

    private String toStringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private List<String> toStringList(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<>();
        for (Object item : (List<?>) value) {
            if (item != null) {
                result.add(String.valueOf(item));
            }
        }
        return result;
    }

    /**
     * 图谱标签或分类的规范键与展示名
     */
    private static class GraphLabel {

        /**
         * 规范键
         */
        private final String key;

        /**
         * 展示名称
         */
        private final String name;

        private GraphLabel(String key, String name) {
            this.key = key;
            this.name = name;
        }

        private String getKey() {
            return key;
        }

        private String getName() {
            return name;
        }
    }

    /**
     * 推荐查询候选
     */
    private static class GraphCandidate {

        /**
         * 图片 ID
         */
        private Long pictureId;

        /**
         * 匹配分
         */
        private Integer score;

        /**
         * 共同标签
         */
        private List<String> sharedTags;

        /**
         * 共同分类
         */
        private List<String> sharedCategories;

        private Long getPictureId() {
            return pictureId;
        }

        private void setPictureId(Long pictureId) {
            this.pictureId = pictureId;
        }

        private Integer getScore() {
            return score;
        }

        private void setScore(Integer score) {
            this.score = score;
        }

        private List<String> getSharedTags() {
            return sharedTags;
        }

        private void setSharedTags(List<String> sharedTags) {
            this.sharedTags = sharedTags;
        }

        private List<String> getSharedCategories() {
            return sharedCategories;
        }

        private void setSharedCategories(List<String> sharedCategories) {
            this.sharedCategories = sharedCategories;
        }
    }
}
