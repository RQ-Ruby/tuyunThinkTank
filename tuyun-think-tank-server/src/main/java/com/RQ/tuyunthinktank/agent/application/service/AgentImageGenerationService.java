package com.RQ.tuyunthinktank.agent.application.service;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.agent.infrastructure.storage.AgentLocalMultipartFile;
import com.RQ.tuyunthinktank.common.LocalGalleryAssetResolver;
import com.RQ.tuyunthinktank.config.CosClientConfig;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.model.dto.picture.PictureUploadRequest;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 千问图像生成与编辑能力。普通 Agent 对话仍由 DeepSeek 多模态模型负责，
 * 只有用户明确选择创作模式并调用 generate_image 工具时才进入图片生成模型。
 */
@Slf4j
@Service
public class AgentImageGenerationService {

    private static final DateTimeFormatter NAME_TIME = DateTimeFormatter.ofPattern("MMdd-HHmm");

    @Resource private TuyunProperties properties;
    @Resource private PictureService pictureService;
    @Resource private PicturePermissionService picturePermissionService;
    @Resource private LocalGalleryAssetResolver localGalleryAssetResolver;
    @Resource private CosClientConfig cosClientConfig;
    @Resource private ObjectMapper objectMapper;

    public PictureVO generate(User user, String prompt, String mode, Long referencePictureId, Long spaceId) throws Exception {
        if (StrUtil.isBlank(prompt)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请描述要生成的图片内容");
        }
        String normalizedMode = normalizeMode(mode);
        TuyunProperties.ImageGeneration config = requireConfig();
        String model = modelFor(config, normalizedMode);
        String referenceImage = resolveReference(referencePictureId, user);

        java.util.List<Map<String, Object>> content = new java.util.ArrayList<>();
        if (StrUtil.isNotBlank(referenceImage)) {
            Map<String, Object> image = new LinkedHashMap<>();
            image.put("image", referenceImage);
            content.add(image);
        }
        Map<String, Object> text = new LinkedHashMap<>();
        text.put("text", prompt.trim());
        content.add(text);
        Map<String, Object> userMessage = new LinkedHashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", content);
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("messages", java.util.List.of(userMessage));
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("prompt_extend", true);
        parameters.put("watermark", false);
        if (StrUtil.isNotBlank(config.getDefaultSize())) {
            parameters.put("size", config.getDefaultSize().replace("x", "*"));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("input", input);
        body.put("parameters", parameters);

        String endpoint = generationEndpoint(config.getBaseUrl());
        int timeout = config.getTimeoutMs() <= 0 ? 120000 : config.getTimeoutMs();
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + config.getApiKey())
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(objectMapper.writeValueAsString(body))
                .timeout(timeout)
                .execute()) {
            if (!response.isOk()) {
                log.warn("图像生成服务返回 HTTP {}，mode={}", response.getStatus(), normalizedMode);
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片生成服务暂时不可用（HTTP " + response.getStatus() + "）");
            }
            byte[] imageBytes = readGeneratedImage(response.body());
            Path file = saveGenerated(imageBytes);
            PictureUploadRequest upload = new PictureUploadRequest();
            upload.setSpaceId(spaceId);
            upload.setPicName("AI创作 · " + modeLabel(normalizedMode) + " · " + NAME_TIME.format(LocalDateTime.now()));
            AgentLocalMultipartFile multipart = new AgentLocalMultipartFile("file", file.getFileName().toString(),
                    "image/png", imageBytes);
            return pictureService.uploadPicture(multipart, upload, user);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.warn("图像生成请求失败，mode={}，error={}", normalizedMode, e.getMessage());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片生成失败，请稍后重试");
        }
    }

    public String modeLabel(String mode) {
        return switch (normalizeMode(mode)) {
            case "studio" -> "旗舰精绘";
            case "draft" -> "极速草图";
            case "transparent" -> "透明素材";
            case "blend" -> "多图融合";
            default -> "标准创作";
        };
    }

    private String normalizeMode(String mode) {
        String value = StrUtil.blankToDefault(mode, "standard").trim().toLowerCase();
        return switch (value) {
            case "studio", "draft", "transparent", "blend", "standard" -> value;
            default -> "standard";
        };
    }

    private String modelFor(TuyunProperties.ImageGeneration config, String mode) {
        return switch (mode) {
            case "studio" -> config.getQualityModel();
            case "draft" -> config.getDraftModel();
            case "transparent", "blend" -> config.getReferenceModel();
            default -> config.getStandardModel();
        };
    }

    private TuyunProperties.ImageGeneration requireConfig() {
        TuyunProperties.Ai ai = properties == null ? null : properties.getAi();
        TuyunProperties.ImageGeneration config = ai == null ? null : ai.getImageGeneration();
        TuyunProperties.VisionFallback fallback = ai == null ? null : ai.getVisionFallback();
        if (config == null) {
            config = new TuyunProperties.ImageGeneration();
        }
        if (StrUtil.isBlank(config.getApiKey()) && fallback != null) {
            config.setApiKey(fallback.getApiKey());
        }
        if (StrUtil.isBlank(config.getBaseUrl()) && fallback != null) {
            config.setBaseUrl(fallback.getBaseUrl());
        }
        if (StrUtil.isBlank(config.getApiKey())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片生成服务未配置 API Key");
        }
        return config;
    }

    private String generationEndpoint(String baseUrl) {
        String base = StrUtil.blankToDefault(baseUrl, "https://dashscope.aliyuncs.com/api/v1").trim();
        return StrUtil.removeSuffix(base, "/") + "/services/aigc/multimodal-generation/generation";
    }

    private String resolveReference(Long referencePictureId, User user) throws Exception {
        if (referencePictureId == null) {
            return null;
        }
        Picture picture = pictureService.getPictureByIdWithCache(referencePictureId);
        if (picture == null || !picturePermissionService.canView(picture, user)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "没有读取参考图片的权限");
        }
        String url = StrUtil.blankToDefault(picture.getUrl(), picture.getThumbnailUrl());
        if (StrUtil.isBlank(url)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "参考图片地址为空");
        }
        if (url.startsWith("data:")) {
            return url;
        }
        Path local = localGalleryAssetResolver.resolve(url);
        if (local != null) {
            String type = Files.probeContentType(local);
            return "data:" + StrUtil.blankToDefault(type, "image/png") + ";base64,"
                    + Base64.getEncoder().encodeToString(Files.readAllBytes(local));
        }
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        String host = cosClientConfig == null ? null : cosClientConfig.getHost();
        if (StrUtil.isNotBlank(host)) {
            return StrUtil.removeSuffix(host.trim(), "/") + (url.startsWith("/") ? url : "/" + url);
        }
        throw new BusinessException(ErrorCode.OPERATION_ERROR, "参考图片无法转换为生成服务可读取地址");
    }

    private byte[] readGeneratedImage(String responseBody) throws Exception {
        JSONObject root = JSONUtil.parseObj(responseBody);
        JSONArray data = root.getJSONArray("data");
        String imageUrl = null;
        String base64 = null;
        if (data != null && !data.isEmpty()) {
            JSONObject item = data.getJSONObject(0);
            imageUrl = item == null ? null : item.getStr("url");
            base64 = item == null ? null : item.getStr("b64_json");
        }
        JSONObject output = root.getJSONObject("output");
        JSONArray choices = output == null ? null : output.getJSONArray("choices");
        if (StrUtil.isBlank(imageUrl) && StrUtil.isBlank(base64) && choices != null && !choices.isEmpty()) {
            JSONObject message = choices.getJSONObject(0).getJSONObject("message");
            JSONArray content = message == null ? null : message.getJSONArray("content");
            if (content != null && !content.isEmpty()) {
                JSONObject item = content.getJSONObject(0);
                imageUrl = item == null ? null : item.getStr("image");
            }
        }
        if (StrUtil.isNotBlank(base64)) {
            return Base64.getDecoder().decode(base64);
        }
        if (StrUtil.isBlank(imageUrl)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片生成服务没有返回有效图片地址");
        }
        String url = imageUrl;
        try (HttpResponse imageResponse = HttpRequest.get(url).timeout(120000).execute()) {
            if (!imageResponse.isOk()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "生成图片下载失败（HTTP " + imageResponse.getStatus() + "）");
            }
            return imageResponse.bodyBytes();
        }
    }

    private Path saveGenerated(byte[] bytes) throws Exception {
        Path root = Paths.get(properties.getAgent().getAttachmentDir(), "generated").toAbsolutePath().normalize();
        Files.createDirectories(root);
        Path target = root.resolve("generated-" + UUID.randomUUID() + ".png").normalize();
        Files.write(target, bytes);
        return target;
    }
}
