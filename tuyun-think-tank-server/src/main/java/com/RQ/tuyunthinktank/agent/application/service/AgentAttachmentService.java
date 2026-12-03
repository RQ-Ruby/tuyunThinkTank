package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentAttachmentMapper;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Service;
import org.apache.tika.Tika;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

/** Agent 附件上传与所有权校验。 */
@Service
public class AgentAttachmentService {

    private static final Tika TIKA = new Tika();

    private final AgentAttachmentMapper attachmentMapper;
    private final TuyunProperties properties;

    public AgentAttachmentService(AgentAttachmentMapper attachmentMapper, TuyunProperties properties) {
        this.attachmentMapper = attachmentMapper;
        this.properties = properties;
    }

    public AgentAttachment upload(MultipartFile file, Long userId) throws IOException {
        if (file == null || file.isEmpty()) throw new BusinessException(ErrorCode.PARAMS_ERROR, "附件不能为空");
        if (file.getSize() > properties.getAgent().getMaxAttachmentSize()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "附件不能超过 20MB");
        }
        String name = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "bin";
        if (!List.of("jpg", "jpeg", "png", "webp").contains(ext)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "只支持 JPG、PNG、WEBP 图片附件");
        }
        String mediaType;
        try (java.io.InputStream inputStream = file.getInputStream()) {
            mediaType = TIKA.detect(inputStream, name).toLowerCase();
        }
        boolean supported = mediaType.equals("image/jpeg") || mediaType.equals("image/png") || mediaType.equals("image/webp");
        if (!supported) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "文件内容不是受支持的图片");
        }
        if ("jpg".equals(ext) || "jpeg".equals(ext)) {
            if (!"image/jpeg".equals(mediaType)) throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片扩展名与实际内容不一致");
        } else if (!("image/" + ext).equals(mediaType)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片扩展名与实际内容不一致");
        }
        Path root = Paths.get(properties.getAgent().getAttachmentDir()).toAbsolutePath().normalize();
        Files.createDirectories(root);
        String id = UUID.randomUUID().toString().replace("-", "");
        Path target = root.resolve(id + "." + ext).normalize();
        if (!target.startsWith(root)) throw new BusinessException(ErrorCode.PARAMS_ERROR, "附件路径非法");
        file.transferTo(target);
        AgentAttachment attachment = new AgentAttachment();
        attachment.setId(id);
        attachment.setUserId(userId);
        attachment.setOriginalName(name);
        attachment.setFilePath(target.toString());
        attachment.setContentType(file.getContentType());
        attachment.setSize(file.getSize());
        attachment.setStatus("UPLOADED");
        attachment.setCreateTime(new Date());
        attachmentMapper.insert(attachment);
        return attachment;
    }

    public AgentAttachment getOwned(String id, Long userId) {
        if (id == null || id.isBlank()) throw new BusinessException(ErrorCode.PARAMS_ERROR, "附件编号不能为空");
        AgentAttachment attachment = attachmentMapper.selectById(id);
        if (attachment == null || !userId.equals(attachment.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "附件不存在");
        }
        return attachment;
    }

    public List<AgentAttachment> getOwned(List<String> ids, Long userId) {
        if (ids == null || ids.isEmpty()) return new ArrayList<>();
        List<String> uniqueIds = new ArrayList<>();
        for (String id : ids) {
            if (id == null || id.isBlank()) throw new BusinessException(ErrorCode.PARAMS_ERROR, "附件编号不能为空");
            if (!uniqueIds.contains(id)) uniqueIds.add(id);
        }
        List<AgentAttachment> rows = attachmentMapper.selectList(new QueryWrapper<AgentAttachment>()
                .in("id", uniqueIds)
                .eq("userId", userId));
        java.util.Map<String, AgentAttachment> attachmentMap = new java.util.HashMap<>();
        for (AgentAttachment attachment : rows) attachmentMap.put(attachment.getId(), attachment);
        List<AgentAttachment> result = new ArrayList<>();
        for (String id : ids) {
            AgentAttachment attachment = attachmentMap.get(id);
            if (attachment == null) throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "附件不存在");
            result.add(attachment);
        }
        return result;
    }

    public Path path(AgentAttachment attachment) {
        return Paths.get(attachment.getFilePath()).toAbsolutePath().normalize();
    }
}