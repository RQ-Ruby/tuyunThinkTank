package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.AgentToolReporter;
import com.RQ.tuyunthinktank.agent.domain.tool.CandidatePicture;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.vector.ai.PictureVisionReranker;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 根据用户原话查看多路候选图片，由视觉模型自行决定最终顺序。 */
@Component
public class RankPicturesTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;
    @Resource private PictureVisionReranker pictureVisionReranker;
    @Resource private AgentToolSupport support;
    @Resource private AgentToolReporter reporter;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("rank_pictures").displayName("AI 看图排序").category("检索")
                .description("把多路检索得到的候选图片和用户原话交给视觉模型逐图查看，由视觉模型自行决定最终顺序。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "query", AgentSchema.property("string", "用户原始搜索需求"),
                        "pictureIds", AgentSchema.array("候选图片编号列表，最多 12 张"),
                        "limit", AgentSchema.property("integer", "最终返回数量")
                ), "query", "pictureIds")).readOnly(true).requiresConfirmation(false).timeoutMs(120000).sortOrder(45).build();
    }

    @Override public ToolResult execute(ToolContext context, Map<String, Object> args) throws Exception {
        String query = AgentToolArguments.text(args, "query");
        if (query == null || query.isBlank()) return ToolResult.clarification("请提供用户原始搜索需求");
        List<String> rawIds = AgentToolArguments.strings(args, "pictureIds");
        List<Long> ids = new ArrayList<>();
        for (String raw : rawIds) {
            try {
                Long id = Long.valueOf(raw);
                if (!ids.contains(id)) ids.add(id);
            } catch (NumberFormatException ignored) {
            }
        }
        int limit = AgentToolArguments.intValue(args, "limit", 8, 1, 12);
        ids = ids.subList(0, Math.min(ids.size(), 12));
        if (ids.isEmpty()) return ToolResult.clarification("请提供要比较的候选图片编号");

        List<PictureVO> pictures = new ArrayList<>();
        Map<Long, List<String>> routeMembership = new LinkedHashMap<>();
        Map<Long, Picture> pictureMap = new LinkedHashMap<>();
        for (Long id : ids) {
            Picture picture = pictureService.getById(id);
            if (picture == null || !permissionService.canView(picture, context.getActor().getUser())) continue;
            PictureVO vo = pictureService.getPictureVO(picture, null);
            pictures.add(vo);
            pictureMap.put(id, picture);
            routeMembership.put(id, List.of("多路检索候选"));
        }
        if (pictures.isEmpty()) return ToolResult.denied("这些候选图片不存在或没有查看权限");

        Map<Long, Double> scores = pictureVisionReranker.score(query, query, pictures,
                routeMembership, 110000);
        List<CandidatePicture> candidates = new ArrayList<>();
        for (PictureVO vo : pictures) {
            Double score = scores.get(vo.getId());
            if (score == null) continue;
            Picture picture = pictureMap.get(vo.getId());
            candidates.add(CandidatePicture.builder().pictureId(vo.getId()).revision(picture.getRevision())
                    .score(support.normalizeScore(score)).reason("AI 看图排序").picture(vo).build());
        }
        candidates.sort(Comparator.comparing(CandidatePicture::getScore,
                Comparator.nullsLast(Comparator.reverseOrder())));
        List<CandidatePicture> selected = new ArrayList<>(candidates.subList(0, Math.min(candidates.size(), limit)));
        Map<String, Object> batch = reporter.publishCandidates(context, descriptor().getName(), "AI 独立识图排序",
                Map.of("query", query, "candidateCount", pictures.size()), selected);
        return ToolResult.ok(selected.isEmpty() ? "视觉模型没有选出匹配图片" : "视觉模型已完成候选排序",
                Map.of("query", query, "rankedCandidates", selected, "batch", batch));
    }
}
