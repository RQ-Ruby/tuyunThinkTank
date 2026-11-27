package com.RQ.tuyunthinktank.agent.application.tool;

import com.RQ.tuyunthinktank.agent.domain.tool.AgentTool;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolContext;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.RQ.tuyunthinktank.agent.domain.tool.ToolResult;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.PictureImportRecord;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.PictureImportRecordMapper;
import com.RQ.tuyunthinktank.model.dto.picture.PictureUploadRequest;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PictureService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** A06：把有权复用的作品复制到目标空间，按请求编号幂等。 */
@Component
public class ImportToLibraryTool implements AgentTool {
    @Resource private PictureService pictureService;
    @Resource private AgentToolSupport support;
    @Resource private PictureImportRecordMapper importRecordMapper;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("import_to_library").displayName("导入企业图库").category("写入")
                .description("复制一张当前账号有权复用的作品到目标空间。原图不修改；可继续提交审核。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "sourcePictureId", AgentSchema.property("integer", "来源图片编号"),
                        "targetSpaceId", AgentSchema.property("integer", "目标空间编号"),
                        "submit", AgentSchema.property("boolean", "是否立即提交审核"),
                        "requestId", AgentSchema.property("string", "请求幂等编号，可不填")
                ), "sourcePictureId", "targetSpaceId")).readOnly(false).requiresConfirmation(false).timeoutMs(30000).sortOrder(60).build();
    }

    @Override @Transactional(rollbackFor = Exception.class)
    public ToolResult execute(ToolContext context, Map<String, Object> args) {
        User user = context.getActor().getUser();
        Long sourceId = AgentToolArguments.longValue(args, "sourcePictureId");
        Long targetSpaceId = AgentToolArguments.longValue(args, "targetSpaceId");
        if (sourceId == null || targetSpaceId == null) {
            return ToolResult.clarification("请说明要导入哪张图片、导入哪个图库");
        }
        Picture source = support.visiblePicture(sourceId, user);
        if (!support.canUpload(targetSpaceId, user)) return ToolResult.denied("目标图库没有上传权限");
        if (!support.sourceReusable(source, user)) return ToolResult.denied("这张图片不允许跨空间复用");
        if (targetSpaceId.equals(source.getSpaceId())) {
            return ToolResult.ok("该图片已经在目标图库中",
                    Map.of("pictureId", source.getId(), "targetSpaceId", targetSpaceId, "status", "EXISTING"));
        }
        String requestId = AgentToolArguments.text(args, "requestId");
        if (requestId == null || requestId.isBlank()) {
            requestId = context.getTurn().getClientRequestId() + ":" + sourceId + ":" + targetSpaceId;
        }
        PictureImportRecord existing = importRecordMapper.selectOne(new QueryWrapper<PictureImportRecord>()
                .eq("operatorId", user.getId()).eq("requestId", requestId).last("LIMIT 1"));
        if (existing != null && targetExists(existing)) {
            return resultFromRecord(existing, true);
        }
        PictureImportRecord sameVersion = importRecordMapper.selectOne(new QueryWrapper<PictureImportRecord>()
                .eq("targetSpaceId", targetSpaceId).eq("sourcePictureId", source.getId())
                .eq("sourceRevision", source.getRevision() == null ? 0 : source.getRevision()).last("LIMIT 1"));
        if (sameVersion != null && targetExists(sameVersion)) return resultFromRecord(sameVersion, true);
        PictureImportRecord record = existing != null ? existing : (sameVersion != null ? sameVersion : new PictureImportRecord());
        if (record.getId() == null) {
            record.setOperatorId(user.getId());
            record.setRequestId(requestId);
            record.setSourcePictureId(source.getId());
            record.setSourceRevision(source.getRevision() == null ? 0 : source.getRevision());
            record.setSourceSpaceId(source.getSpaceId());
            record.setTargetSpaceId(targetSpaceId);
            record.setStatus("DRAFT_CREATED");
            importRecordMapper.insert(record);
        } else {
            record.setStatus("DRAFT_CREATED"); record.setErrorMessage(null);
        }


        PictureUploadRequest request = new PictureUploadRequest();
        request.setSpaceId(targetSpaceId);
        request.setPicName(source.getName());
        request.setUrl(source.getUrl());
        PictureVO target;
        try {
            target = pictureService.uploadPicture(source.getUrl(), request, user);
            record.setTargetPictureId(target.getId());
            if (AgentToolArguments.bool(args, "submit")) {
                Long submissionId = pictureService.submitPicture(target.getId(), requestId + ":submit", user);
                record.setSubmissionId(submissionId);
                record.setStatus("SUBMITTED");
            }
            importRecordMapper.updateById(record);
        } catch (Exception e) {
            record.setStatus("FAILED");
            record.setErrorMessage(limit(e.getMessage(), 1000));
            importRecordMapper.updateById(record);
            return ToolResult.failed("创建目标草稿失败，未报告导入成功", "IMPORT_FAILED", true);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sourcePictureId", source.getId());
        data.put("targetSpaceId", targetSpaceId);
        data.put("pictureId", target.getId());
        data.put("revision", target.getRevision());
        data.put("submissionId", record.getSubmissionId());
        data.put("status", record.getStatus());
        return ToolResult.ok(record.getSubmissionId() == null
                ? "目标草稿已创建，可以继续提交审核"
                : "目标草稿已创建并提交审核", data);
    }

    private ToolResult resultFromRecord(PictureImportRecord record, boolean reused) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sourcePictureId", record.getSourcePictureId());
        data.put("targetSpaceId", record.getTargetSpaceId());
        data.put("pictureId", record.getTargetPictureId());
        data.put("submissionId", record.getSubmissionId());
        data.put("status", record.getStatus());
        data.put("reused", reused);
        return ToolResult.ok("已返回相同请求的导入回执", data);
    }

    private boolean targetExists(PictureImportRecord record) {
        return record.getTargetPictureId() != null && pictureService.getById(record.getTargetPictureId()) != null;
    }

    private String limit(String value, int max) {
        if (value == null) return null;
        return value.length() <= max ? value : value.substring(0, max);
    }
}
