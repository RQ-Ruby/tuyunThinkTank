package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.domain.react.AgentSelectionView;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentCandidateBatch;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentCandidateItem;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentSelection;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentCandidateBatchMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentCandidateItemMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentSelectionMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.sse.AgentEventPublisher;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** 候选批次、卡片选择和“上一批第二张”语义的持久化服务。 */
@Slf4j
@Service
public class AgentCandidateService {

    @Resource
    private AgentCandidateBatchMapper batchMapper;

    @Resource
    private AgentCandidateItemMapper itemMapper;

    @Resource
    private AgentSelectionMapper selectionMapper;

    @Resource
    private AgentEventPublisher eventPublisher;

    @Resource
    private ObjectMapper objectMapper;

    public Map<String, Object> publish(ToolContext context, String sourceTool, String title,
                                       Map<String, Object> scope, List<CandidatePicture> pictures) {
        if (context == null || context.getTurn() == null || pictures == null || pictures.isEmpty()) {
            return Collections.emptyMap();
        }
        List<CandidatePicture> uniquePictures = dedupePictures(pictures);
        if (uniquePictures.isEmpty()) {
            return Collections.emptyMap();
        }
        int batchNo = nextBatchNo(context.getTurn().getId());
        AgentCandidateBatch batch = new AgentCandidateBatch();
        batch.setChatId(context.getChat().getId());
        batch.setTurnId(context.getTurn().getId());
        batch.setToolCallId(context.getToolCall() == null ? null : context.getToolCall().getCallId());
        batch.setBatchNo(batchNo);
        batch.setSourceTool(sourceTool);
        batch.setScopeJson(toJson(scope == null ? Collections.emptyMap() : scope));
        batch.setTitle(title == null ? "候选图片" : title);
        batchMapper.insert(batch);

        List<Map<String, Object>> items = new ArrayList<>();
        int sequence = 1;
        for (CandidatePicture picture : uniquePictures) {
            if (picture == null || picture.getPictureId() == null) continue;
            AgentCandidateItem item = new AgentCandidateItem();
            item.setBatchId(batch.getId());
            item.setSequenceNo(sequence);
            item.setPictureId(picture.getPictureId());
            item.setPictureRevision(picture.getRevision() == null ? 0 : picture.getRevision());
            item.setScore(picture.getScore() == null ? null : BigDecimal.valueOf(picture.getScore()));
            item.setMatchReason(picture.getReason());
            item.setSnapshotJson(toJson(picture.getPicture()));
            itemMapper.insert(item);
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("batchId", batch.getId());
            value.put("itemId", item.getId());
            value.put("sequenceNo", sequence);
            value.put("pictureId", picture.getPictureId());
            value.put("pictureRevision", item.getPictureRevision());
            value.put("score", picture.getScore() == null ? null : Math.min(99.999999D, Math.max(0D, picture.getScore())));
            value.put("reason", picture.getReason());
            value.put("picture", picture.getPicture());
            items.add(value);
            sequence++;
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("batchId", batch.getId());
        payload.put("batchNo", batchNo);
        payload.put("title", batch.getTitle());
        payload.put("sourceTool", sourceTool);
        payload.put("items", items);
        eventPublisher.publish(context.getTurn().getId(), "candidate.batch", payload);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("batchId", batch.getId());
        result.put("batchNo", batchNo);
        result.put("items", items);
        return result;
    }

    private List<CandidatePicture> dedupePictures(List<CandidatePicture> pictures) {
        Set<String> seen = new LinkedHashSet<>();
        List<CandidatePicture> unique = new ArrayList<>();
        for (CandidatePicture picture : pictures) {
            if (picture == null || picture.getPictureId() == null) continue;
            String key = snapshotKey(toJson(picture.getPicture()), picture.getPictureId());
            if (seen.add(key)) unique.add(picture);
        }
        return unique;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> select(Long chatId, Long batchId, Long itemId, boolean selected, Long userId) {
        if (chatId == null || batchId == null || itemId == null || userId == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "选择参数不完整，请重新选择");
        }
        AgentCandidateItem item = itemMapper.selectOne(new QueryWrapper<AgentCandidateItem>()
                .eq("id", itemId).eq("batchId", batchId));
        if (item == null) throw new BusinessException(ErrorCode.PARAMS_ERROR, "候选图片已更新，请重新搜索后选择");
        AgentCandidateBatch batch = batchMapper.selectById(batchId);
        if (batch == null || !chatId.equals(batch.getChatId())) throw new BusinessException(ErrorCode.PARAMS_ERROR, "当前会话的候选列表已变化，请重新搜索");

        // 先取消当前会话中的有效选择，再复用唯一索引对应的历史行。
        // 直接 INSERT 会在“选中 -> 取消 -> 再选中”时触发 uk_agent_selection_item 冲突。
        selectionMapper.update(null, new LambdaUpdateWrapper<AgentSelection>()
                .eq(AgentSelection::getChatId, chatId)
                .eq(AgentSelection::getIsActive, 1)
                .set(AgentSelection::getIsActive, 0));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("chatId", chatId);
        result.put("batchId", batchId);
        result.put("itemId", itemId);
        result.put("pictureId", item.getPictureId());
        result.put("sequenceNo", item.getSequenceNo());
        result.put("name", nameFromSnapshot(item.getSnapshotJson()));
        result.put("selected", selected);
        if (selected) {
            AgentSelection selection = selectionMapper.selectOne(new QueryWrapper<AgentSelection>()
                    .eq("chatId", chatId)
                    .eq("batchId", batchId)
                    .eq("itemId", itemId)
                    .last("LIMIT 1"));
            if (selection == null) {
                selection = new AgentSelection();
                selection.setChatId(chatId);
                selection.setBatchId(batchId);
                selection.setItemId(itemId);
            }
            selection.setPictureId(item.getPictureId());
            selection.setPictureRevision(item.getPictureRevision());
            selection.setSelectionMode("SINGLE");
            selection.setSelectionSource("CLICK");
            selection.setSelectedBy(userId);
            selection.setIsActive(1);
            selection.setSelectedAt(new Date());
            if (selection.getId() == null) {
                selectionMapper.insert(selection);
            } else {
                selectionMapper.updateById(selection);
            }
        }
        return result;
    }

    public Map<String, Object> latestBatch(Long chatId) {
        AgentCandidateBatch batch = batchMapper.selectOne(new QueryWrapper<AgentCandidateBatch>()
                .eq("chatId", chatId).orderByDesc("id").last("LIMIT 1"));
        if (batch == null) return Collections.emptyMap();
        List<AgentCandidateItem> items = itemMapper.selectList(new QueryWrapper<AgentCandidateItem>()
                .eq("batchId", batch.getId()).orderByAsc("sequenceNo"));
        List<Map<String, Object>> values = new ArrayList<>();
        Set<String> seenSnapshots = new LinkedHashSet<>();
        for (AgentCandidateItem item : items) {
            String snapshotKey = snapshotKey(item.getSnapshotJson(), item.getPictureId());
            if (!seenSnapshots.add(snapshotKey)) continue;
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("batchId", batch.getId()); value.put("itemId", item.getId());
            value.put("sequenceNo", item.getSequenceNo()); value.put("pictureId", item.getPictureId());
            value.put("pictureRevision", item.getPictureRevision()); value.put("score", item.getScore());
            value.put("reason", item.getMatchReason());
            try { value.put("picture", objectMapper.readValue(item.getSnapshotJson(), Map.class)); }
            catch (Exception e) { value.put("picture", Collections.emptyMap()); }
            values.add(value);
        }
        return Map.of("batchId", batch.getId(), "batchNo", batch.getBatchNo(),
                "title", batch.getTitle(), "sourceTool", batch.getSourceTool(), "items", values);
    }
    private String snapshotKey(String snapshotJson, Long pictureId) {
        try {
            JsonNode node = snapshotJson == null ? null : objectMapper.readTree(snapshotJson);
            String url = node == null ? "" : node.path("url").asText("");
            if (!url.isBlank()) return url;
        } catch (Exception ignored) {
            // 旧快照损坏时仍然允许按图片编号去重。
        }
        return "id:" + pictureId;
    }

    public List<AgentSelectionView> activeSelections(Long chatId) {
        List<AgentSelection> selections = selectionMapper.selectList(new QueryWrapper<AgentSelection>()
                .eq("chatId", chatId).eq("isActive", 1).orderByAsc("selectedAt"));
        if (selections.isEmpty()) return Collections.emptyList();
        List<Long> itemIds = selections.stream().map(AgentSelection::getItemId)
                .filter(Objects::nonNull).distinct().toList();
        Map<Long, AgentCandidateItem> itemMap = itemIds.isEmpty() ? Collections.emptyMap()
                : itemMapper.selectList(new QueryWrapper<AgentCandidateItem>().in("id", itemIds)).stream()
                .collect(java.util.stream.Collectors.toMap(AgentCandidateItem::getId, item -> item));
        List<AgentSelectionView> views = new ArrayList<>();
        for (AgentSelection selection : selections) {
            AgentCandidateItem item = itemMap.get(selection.getItemId());
            if (item == null) continue;
            views.add(AgentSelectionView.builder()
                    .batchId(selection.getBatchId())
                    .itemId(selection.getItemId())
                    .pictureId(selection.getPictureId())
                    .pictureRevision(selection.getPictureRevision())
                    .sequenceNo(item.getSequenceNo())
                    .name(nameFromSnapshot(item.getSnapshotJson()))
                    .build());
        }
        return views;
    }

    public String lastBatchSummary(Long chatId) {
        AgentCandidateBatch batch = batchMapper.selectOne(new QueryWrapper<AgentCandidateBatch>()
                .eq("chatId", chatId).orderByDesc("id").last("LIMIT 1"));
        if (batch == null) return "";
        List<AgentCandidateItem> items = itemMapper.selectList(new QueryWrapper<AgentCandidateItem>()
                .eq("batchId", batch.getId()).orderByAsc("sequenceNo"));
        StringBuilder builder = new StringBuilder();
        for (AgentCandidateItem item : items) {
            if (builder.length() > 0) builder.append("；");
            builder.append("#").append(item.getSequenceNo()).append(" ")
                    .append(item.getPictureId()).append(" ").append(nameFromSnapshot(item.getSnapshotJson()));
        }
        return builder.toString();
    }

    private int nextBatchNo(Long turnId) {
        List<AgentCandidateBatch> rows = batchMapper.selectList(new QueryWrapper<AgentCandidateBatch>()
                .eq("turnId", turnId).orderByDesc("batchNo").last("LIMIT 1"));
        return rows.isEmpty() || rows.get(0).getBatchNo() == null ? 1 : rows.get(0).getBatchNo() + 1;
    }

    private String limit(String value, int max) { return value == null || value.length() <= max ? value : value.substring(0, max); }

    private String nameFromSnapshot(String snapshotJson) {
        try {
            if (snapshotJson == null || snapshotJson.isBlank()) return "";
            return objectMapper.readTree(snapshotJson).path("name").asText("");
        } catch (Exception e) {
            return "";
        }
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception e) {
            return "{}";
        }
    }
}