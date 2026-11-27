package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentAttachment;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentAttachmentMapper;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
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

    @Resource
    private AgentAttachmentMapper attachmentMapper;

    @Resource
    private TuyunProperties properties;

    public AgentAttachment upload(MultipartFile file, Long userId) throws IOException {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("附件不能为空");
        if (file.getSize() > properties.getAgent().getMaxAttachmentSize()) {
            throw new IllegalArgumentException("附件超过大小限制");
        }
        String name = file.getOriginalFilename() == null ? "image" : file.getOriginalFilename();
        String ext = name.contains(".") ? name.substring(name.lastIndexOf('.') + 1).toLowerCase() : "bin";
        if (!List.of("jpg", "jpeg", "png", "webp", "gif").contains(ext)) {
            throw new IllegalArgumentException("只支持 jpg、png、webp 图片附件");
        }
        Path root = Paths.get(properties.getAgent().getAttachmentDir()).toAbsolutePath().normalize();
        Files.createDirectories(root);
        String id = UUID.randomUUID().toString().replace("-", "");
        Path target = root.resolve(id + "." + ext).normalize();
        if (!target.startsWith(root)) throw new IllegalArgumentException("附件路径非法");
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
        if (id == null || id.isBlank()) throw new IllegalArgumentException("附件编号不能为空");
        AgentAttachment attachment = attachmentMapper.selectById(id);
        if (attachment == null || !userId.equals(attachment.getUserId())) {
            throw new IllegalArgumentException("附件不存在");
        }
        return attachment;
    }

    public List<AgentAttachment> getOwned(List<String> ids, Long userId) {
        if (ids == null || ids.isEmpty()) return new ArrayList<>();
        List<AgentAttachment> result = new ArrayList<>();
        for (String id : ids) result.add(getOwned(id, userId));
        return result;
    }

    public Path path(AgentAttachment attachment) {
        return Paths.get(attachment.getFilePath()).toAbsolutePath().normalize();
    }
}