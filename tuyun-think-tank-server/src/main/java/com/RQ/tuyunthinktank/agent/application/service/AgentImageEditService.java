package com.RQ.tuyunthinktank.agent.application.service;

import com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity.AgentEditTask;
import com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper.AgentEditTaskMapper;
import com.RQ.tuyunthinktank.agent.infrastructure.storage.AgentLocalMultipartFile;
import com.RQ.tuyunthinktank.ai.image.DashScopeOutPaintingClient;
import com.RQ.tuyunthinktank.ai.image.model.CreateOutPaintingTaskRequest;
import com.RQ.tuyunthinktank.ai.image.model.CreateOutPaintingTaskResponse;
import com.RQ.tuyunthinktank.common.LocalGalleryAssetResolver;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.dto.picture.PictureUploadRequest;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/** 图片编辑预览：旋转/裁剪保存本地预览，扩图复用现有阿里云异步接口。 */
@Service
public class AgentImageEditService {
    @Resource private AgentEditTaskMapper taskMapper;
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService permissionService;
    @Resource private DashScopeOutPaintingClient aliYunAiApi;
    @Resource private TuyunProperties properties;
    @Resource private ObjectMapper objectMapper;
    @Resource private com.RQ.tuyunthinktank.config.CosClientConfig cosClientConfig;
    @Resource private LocalGalleryAssetResolver localGalleryAssetResolver;

    public AgentEditTask create(com.RQ.tuyunthinktank.model.entity.User user, Long pictureId, String operation, Map<String, Object> args) throws Exception {
        Picture picture = pictureService.getById(pictureId);
        if (picture == null || !permissionService.canEdit(picture, user)) {
            throw new IllegalArgumentException("图片不存在或没有编辑权限");
        }
        AgentEditTask task = new AgentEditTask();
        task.setUserId(user.getId()); task.setSourcePictureId(pictureId);
        task.setSourceRevision(picture.getRevision() == null ? 0 : picture.getRevision());
        task.setOperation(operation); task.setStatus("RUNNING");
        task.setParamsJson(objectMapper.writeValueAsString(args));
        taskMapper.insert(task);
        if ("expand".equalsIgnoreCase(operation)) {
            CreateOutPaintingTaskRequest request = new CreateOutPaintingTaskRequest();
            CreateOutPaintingTaskRequest.Input input = new CreateOutPaintingTaskRequest.Input();
            input.setFunction("expand");
            input.setPrompt(args.get("prompt") == null ? "自然扩展图片边缘，保持主体和原有风格" : String.valueOf(args.get("prompt")));
            input.setBaseImageUrl(picture.getUrl());
            request.setInput(input);
            CreateOutPaintingTaskRequest.Parameters parameters = new CreateOutPaintingTaskRequest.Parameters();
            parameters.setN(1);
            request.setParameters(parameters);
            CreateOutPaintingTaskResponse response = aliYunAiApi.createOutPaintingTask(request);
            if (response.getOutput() == null || response.getOutput().getTaskId() == null) {
                task.setStatus("FAILED"); task.setErrorMessage("扩图任务未返回任务编号");
            } else {
                task.setExternalTaskId(response.getOutput().getTaskId());
                task.setStatus(response.getOutput().getTaskStatus() == null ? "RUNNING" : response.getOutput().getTaskStatus());
            }
            taskMapper.updateById(task);
            return task;
        }
        BufferedImage source = readImage(picture.getUrl());
        BufferedImage edited = "crop".equalsIgnoreCase(operation)
                ? crop(source, args) : rotate(source, args);
        Path preview = savePreview(task.getId(), edited);
        Map<String, Object> params = new LinkedHashMap<>(args);
        params.put("previewPath", preview.toString());
        task.setParamsJson(objectMapper.writeValueAsString(params));
        task.setPreviewUrl("/api/agent/edit/preview/" + task.getId());
        task.setStatus("SUCCEEDED");
        taskMapper.updateById(task);
        return task;
    }

    public AgentEditTask getOwned(Long taskId, Long userId) {
        AgentEditTask task = taskMapper.selectById(taskId);
        if (task == null || !userId.equals(task.getUserId())) throw new IllegalArgumentException("预览任务不存在");
        return task;
    }

    public Path previewPath(AgentEditTask task) {
        try {
            return Paths.get(objectMapper.readTree(task.getParamsJson()).path("previewPath").asText("")).toAbsolutePath().normalize();
        } catch (Exception e) {
            throw new IllegalArgumentException("预览文件不存在");
        }
    }

    /**
     * 把已生成的预览自动保存为草稿，目标空间为空时使用当前用户的个人上传目录。
     */
    public PictureVO saveDraft(User user, Long taskId, Long targetSpaceId) throws Exception {
        AgentEditTask task = getOwned(taskId, user.getId());
        if (!"SUCCEEDED".equals(task.getStatus())) {
            throw new IllegalArgumentException("预览尚未完成");
        }
        Picture source = pictureService.getById(task.getSourcePictureId());
        PictureUploadRequest request = new PictureUploadRequest();
        request.setSpaceId(targetSpaceId);
        request.setPicName(buildDraftName(source, task));
        Path preview = previewPath(task);
        AgentLocalMultipartFile file = new AgentLocalMultipartFile("file", preview.getFileName().toString(),
                "image/png", Files.readAllBytes(preview));
        return pictureService.uploadPicture(file, request, user);
    }

    private String buildDraftName(Picture source, AgentEditTask task) {
        String sourceName = source == null || source.getName() == null ? "图片" : source.getName();
        String operation = "crop".equalsIgnoreCase(task.getOperation()) ? "裁切"
                : "rotate".equalsIgnoreCase(task.getOperation()) ? "旋转" : "编辑";
        return sourceName + " · " + operation + "草稿";
    }

    private BufferedImage readImage(String url) throws Exception {
        if (url != null && url.startsWith("/gallery/")) {
            Path file = localGalleryAssetResolver.resolve(url);
            if (file == null) {
                throw new IllegalArgumentException("源图文件不存在，请确认图库素材已同步到本地");
            }
            BufferedImage image = javax.imageio.ImageIO.read(file.toFile());
            if (image == null) throw new IllegalArgumentException("图片文件无法读取");
            return image;
        }
        String expectedHost = java.net.URI.create(cosClientConfig.getHost()).getHost();
        String actualHost = java.net.URI.create(url).getHost();
        if (expectedHost == null || !expectedHost.equalsIgnoreCase(actualHost)) throw new IllegalArgumentException("只允许读取本项目图片");
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        connection.setConnectTimeout(15000); connection.setReadTimeout(30000);
        try (var input = connection.getInputStream()) {
            BufferedImage image = javax.imageio.ImageIO.read(input);
            if (image == null) throw new IllegalArgumentException("图片格式暂不支持，请转换为 JPG、PNG 或 WebP 后重试");
            return image;
        }
    }

    private BufferedImage rotate(BufferedImage source, Map<String, Object> args) {
        int degrees = (args.get("degrees") instanceof Number ? ((Number) args.get("degrees")).intValue() : 90) % 360;
        if (degrees < 0) degrees += 360;
        if (degrees != 90 && degrees != 180 && degrees != 270) throw new IllegalArgumentException("旋转角度只支持 90/180/270");
        int width = (degrees == 90 || degrees == 270) ? source.getHeight() : source.getWidth();
        int height = (degrees == 90 || degrees == 270) ? source.getWidth() : source.getHeight();
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try {
            double radians = Math.toRadians(degrees);
            graphics.translate((width - source.getWidth() * Math.abs(Math.cos(radians)) - source.getHeight() * Math.abs(Math.sin(radians))) / 2.0,
                    (height - source.getWidth() * Math.abs(Math.sin(radians)) - source.getHeight() * Math.abs(Math.cos(radians))) / 2.0);
            graphics.rotate(radians);
            graphics.drawImage(source, 0, 0, null);
        } finally { graphics.dispose(); }
        return target;
    }

    private BufferedImage crop(BufferedImage source, Map<String, Object> args) {
        int x = number(args, "x", 0), y = number(args, "y", 0);
        int width = number(args, "width", source.getWidth()), height = number(args, "height", source.getHeight());
        if (x < 0 || y < 0 || width <= 0 || height <= 0 || x + width > source.getWidth() || y + height > source.getHeight()) {
            throw new IllegalArgumentException("裁剪范围超出图片");
        }
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try { graphics.drawImage(source.getSubimage(x, y, width, height), 0, 0, null); }
        finally { graphics.dispose(); }
        return target;
    }

    private int number(Map<String, Object> args, String key, int fallback) {
        Object value = args.get(key);
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    private Path savePreview(Long taskId, BufferedImage image) throws Exception {
        Path root = Paths.get(properties.getAgent().getAttachmentDir(), "edits").toAbsolutePath().normalize();
        Files.createDirectories(root);
        Path target = root.resolve("edit-" + taskId + ".png").normalize();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", output);
        Files.write(target, output.toByteArray());
        return target;
    }

}
