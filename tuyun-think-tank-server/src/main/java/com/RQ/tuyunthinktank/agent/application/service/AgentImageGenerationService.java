package com.RQ.tuyunthinktank.agent.application.service;

import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.agent.infrastructure.storage.AgentLocalMultipartFile;
import com.RQ.tuyunthinktank.ai.http.AiHttpException;
import com.RQ.tuyunthinktank.ai.image.ImageGenerationClient;
import com.RQ.tuyunthinktank.ai.image.ImageGenerationRequest;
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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.UUID;

/**
 * 千问图像生成与编辑能力。普通 Agent 对话仍由 DeepSeek 多模态模型负责，
 * 只有用户明确选择创作模式并调用 generate_image 工具时才进入图片生成模型。
 */
@Slf4j
@Service
public class AgentImageGenerationService {

    private static final DateTimeFormatter NAME_TIME = DateTimeFormatter.ofPattern("MMdd-HHmm");

    private final TuyunProperties properties;
    private final PictureService pictureService;
    private final PicturePermissionService picturePermissionService;
    private final LocalGalleryAssetResolver localGalleryAssetResolver;
    private final CosClientConfig cosClientConfig;
    private final ImageGenerationClient imageGenerationClient;

    public AgentImageGenerationService(TuyunProperties properties,
                                       PictureService pictureService,
                                       PicturePermissionService picturePermissionService,
                                       LocalGalleryAssetResolver localGalleryAssetResolver,
                                       CosClientConfig cosClientConfig,
                                       ImageGenerationClient imageGenerationClient) {
        this.properties = properties;
        this.pictureService = pictureService;
        this.picturePermissionService = picturePermissionService;
        this.localGalleryAssetResolver = localGalleryAssetResolver;
        this.cosClientConfig = cosClientConfig;
        this.imageGenerationClient = imageGenerationClient;
    }

    public PictureVO generate(User user, String prompt, String mode, Long referencePictureId, Long spaceId) throws Exception {
        if (StrUtil.isBlank(prompt)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请描述要生成的图片内容");
        }
        String normalizedMode = normalizeMode(mode);
        TuyunProperties.ImageGeneration config = requireConfig();
        String model = modelFor(config, normalizedMode);
        String referenceImage = resolveReference(referencePictureId, user);

        try {
            ImageGenerationRequest request = new ImageGenerationRequest(config.getBaseUrl(), config.getApiKey(),
                    model, prompt.trim(), referenceImage, config.getDefaultSize(), config.getTimeoutMs());
            byte[] imageBytes = imageGenerationClient.generate(request);
            Path file = saveGenerated(imageBytes);
            PictureUploadRequest upload = new PictureUploadRequest();
            upload.setSpaceId(spaceId);
            upload.setPicName("AI创作 · " + modeLabel(normalizedMode) + " · " + NAME_TIME.format(LocalDateTime.now()));
            AgentLocalMultipartFile multipart = new AgentLocalMultipartFile("file", file.getFileName().toString(),
                    "image/png", imageBytes);
            return pictureService.uploadPicture(multipart, upload, user);
        } catch (BusinessException e) {
            throw e;
        } catch (AiHttpException e) {
            if (e.getStatusCode() > 0) {
                log.warn("图像生成服务返回 HTTP {}，mode={}", e.getStatusCode(), normalizedMode);
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "图片生成服务暂时不可用（HTTP " + e.getStatusCode() + "）");
            }
            log.warn("图像生成请求失败，mode={}，error={}", normalizedMode, e.getMessage());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片生成失败，请稍后重试");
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
        TuyunProperties.ImageGeneration source = ai == null ? null : ai.getImageGeneration();
        TuyunProperties.ImageGeneration config = copyImageGeneration(source);
        TuyunProperties.VisionFallback fallback = ai == null ? null : ai.getVisionFallback();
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

    private TuyunProperties.ImageGeneration copyImageGeneration(TuyunProperties.ImageGeneration source) {
        TuyunProperties.ImageGeneration copy = new TuyunProperties.ImageGeneration();
        if (source == null) {
            return copy;
        }
        copy.setBaseUrl(source.getBaseUrl());
        copy.setApiKey(source.getApiKey());
        copy.setStandardModel(source.getStandardModel());
        copy.setQualityModel(source.getQualityModel());
        copy.setDraftModel(source.getDraftModel());
        copy.setReferenceModel(source.getReferenceModel());
        copy.setDefaultSize(source.getDefaultSize());
        copy.setTimeoutMs(source.getTimeoutMs());
        return copy;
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


    private Path saveGenerated(byte[] bytes) throws Exception {
        Path root = Paths.get(properties.getAgent().getAttachmentDir(), "generated").toAbsolutePath().normalize();
        Files.createDirectories(root);
        Path target = root.resolve("generated-" + UUID.randomUUID() + ".png").normalize();
        Files.write(target, bytes);
        return target;
    }
}
