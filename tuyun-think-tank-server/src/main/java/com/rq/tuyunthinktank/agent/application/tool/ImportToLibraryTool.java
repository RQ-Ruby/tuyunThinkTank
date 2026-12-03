package com.rq.tuyunthinktank.agent.application.tool;

import com.rq.tuyunthinktank.agent.domain.tool.AgentTool;
import com.rq.tuyunthinktank.agent.domain.tool.ToolContext;
import com.rq.tuyunthinktank.agent.domain.tool.ToolDescriptor;
import com.rq.tuyunthinktank.agent.domain.tool.ToolResult;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.entity.PictureImportRecord;
import com.rq.tuyunthinktank.agent.infrastructure.persistence.mapper.PictureImportRecordMapper;
import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.model.dto.picture.PictureUploadRequest;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.service.PictureService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.util.LinkedHashMap;
import java.io.File;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;


/** A06：把有权复用的作品复制到目标空间，按请求编号幂等。 */
@Slf4j
@Component
public class ImportToLibraryTool implements AgentTool {
    private static final int REQUEST_ID_MAX_LENGTH = 64;
    @Resource private PictureService pictureService;
    @Resource private AgentToolSupport support;
    @Resource private PictureImportRecordMapper importRecordMapper;
    @Resource private TuyunProperties properties;

    @Override public ToolDescriptor descriptor() {
        return ToolDescriptor.builder().name("import_to_library").displayName("导入企业图库").category("写入")
                .description("复制一张当前账号有权复用的作品到目标空间。原图不修改；可继续提交审核。")
                .inputSchema(AgentSchema.schema(Map.of(
                        "sourcePictureId", AgentSchema.property("integer", "来源图片编号"),
                        "targetSpaceId", AgentSchema.property("integer", "目标空间编号"),
                        "submit", AgentSchema.property("boolean", "是否立即提交审核"),
                        "requestId", AgentSchema.property("string", "请求幂等编号，可不填")
                ), "sourcePictureId", "targetSpaceId")).readOnly(false).requiresConfirmation(true).timeoutMs(90000).sortOrder(60).maxCallsPerTurn(3).build();
    }

    @Override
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
        String requestId = normalizeRequestId(AgentToolArguments.text(args, "requestId"),
                context.getTurn().getClientRequestId(), sourceId, targetSpaceId);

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
        try {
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
                record.setStatus("DRAFT_CREATED");
                record.setErrorMessage(null);
            }
        } catch (Exception e) {
            log.warn("创建图片导入记录失败，operatorId={}, sourcePictureId={}, targetSpaceId={}",
                    user.getId(), sourceId, targetSpaceId, e);
            return ToolResult.failed("导入记录写入失败，请稍后重试", "IMPORT_RECORD_WRITE_FAILED", true);
        }
        PictureUploadRequest request = new PictureUploadRequest();
        request.setSpaceId(targetSpaceId);
        request.setPicName(source.getName());
        request.setUrl(source.getUrl());
        PictureVO target;
        try {
            MultipartFile localFile = toLocalMultipartFile(source);
            target = localFile == null
                    ? pictureService.uploadPicture(source.getUrl(), request, user)
                    : pictureService.uploadPicture(localFile, request, user);
            record.setTargetPictureId(target.getId());
            if (AgentToolArguments.bool(args, "submit")) {
                Long submissionId = pictureService.submitPicture(target.getId(), submissionRequestId(requestId), user);
                record.setSubmissionId(submissionId);
                record.setStatus("SUBMITTED");
            }
            importRecordMapper.updateById(record);
        } catch (Exception e) {
            log.warn("导入图片失败，operatorId={}, sourcePictureId={}, targetSpaceId={}",
                    user.getId(), sourceId, targetSpaceId, e);
            markImportFailed(record, e);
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

    static String normalizeRequestId(String requestedRequestId, String clientRequestId,
                                    Long sourceId, Long targetSpaceId) {
        String candidate = requestedRequestId == null ? "" : requestedRequestId.trim();
        if (candidate.isEmpty()) {
            candidate = "picture-import|" + (clientRequestId == null ? "" : clientRequestId)
                    + "|" + sourceId + "|" + targetSpaceId;
        }
        if (candidate.length() <= REQUEST_ID_MAX_LENGTH) {
            return candidate;
        }
        return UUID.nameUUIDFromBytes(candidate.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String submissionRequestId(String importRequestId) {
        return UUID.nameUUIDFromBytes(("picture-import-submit|" + importRequestId)
                .getBytes(StandardCharsets.UTF_8)).toString();
    }

    private void markImportFailed(PictureImportRecord record, Exception error) {
        if (record == null || record.getId() == null) {
            return;
        }
        try {
            record.setStatus("FAILED");
            record.setErrorMessage(limit(error.getMessage(), 1000));
            importRecordMapper.updateById(record);
        } catch (Exception updateError) {
            log.warn("更新图片导入失败状态失败，recordId={}", record.getId(), updateError);
        }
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

    private MultipartFile toLocalMultipartFile(Picture source) throws IOException {
        String url = source.getUrl();
        if (url == null || !url.startsWith("/gallery/")) {
            return null;
        }
        Path uploadRoot = Paths.get(properties.getUpload().getLocalStorageRoot()).toAbsolutePath().normalize();
        Path galleryRoot = uploadRoot.getParent();
        if (galleryRoot == null) {
            throw new IOException("本地图库目录未配置");
        }
        Path file = galleryRoot.resolve(url.substring("/gallery/".length())).normalize();
        if (!file.startsWith(galleryRoot) || !Files.isRegularFile(file)) {
            throw new IOException("来源图片文件不存在");
        }
        String extension = source.getPicFormat() == null ? "jpg" : source.getPicFormat().toLowerCase();
        String contentType = switch (extension) {
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> "image/jpeg";
        };
        return new ByteArrayMultipartFile("file", "import-" + source.getId() + "." + extension,
                contentType, Files.readAllBytes(file));
    }

    private static class ByteArrayMultipartFile implements MultipartFile {
        private final String name;
        private final String originalFilename;
        private final String contentType;
        private final byte[] content;

        private ByteArrayMultipartFile(String name, String originalFilename, String contentType, byte[] content) {
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.content = content;
        }

        @Override public String getName() { return name; }
        @Override public String getOriginalFilename() { return originalFilename; }
        @Override public String getContentType() { return contentType; }
        @Override public boolean isEmpty() { return content.length == 0; }
        @Override public long getSize() { return content.length; }
        @Override public byte[] getBytes() { return content.clone(); }
        @Override public InputStream getInputStream() { return new java.io.ByteArrayInputStream(content); }
        @Override public void transferTo(File dest) throws IOException {
            Files.copy(new java.io.ByteArrayInputStream(content), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
