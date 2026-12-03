package com.RQ.tuyunthinktank.vector;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.ai.http.AiHttpClient;
import com.RQ.tuyunthinktank.ai.http.AiHttpException;
import com.RQ.tuyunthinktank.common.LocalGalleryAssetResolver;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.model.entity.Picture;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 图片与文字共用的像素级多模态向量编码器。
 *
 * <p>使用阿里云百炼 qwen3-vl-embedding，把图片像素、文字查询和临时参考图
 * 编码到同一个共享向量空间。正式图片向量写入 pgvector；查询文字和临时参考图
 * 只生成一次性向量，不落库。</p>
 */
@Slf4j
@Component
public class PictureEmbeddingClient {

    private static final String MULTIMODAL_EMBEDDING_PATH =
            "/services/embeddings/multimodal-embedding/multimodal-embedding";

    private final TuyunProperties tuyunProperties;
    private final PictureVectorProperties vectorProperties;
    private final LocalGalleryAssetResolver localGalleryAssetResolver;
    private final AiHttpClient httpClient;

    public PictureEmbeddingClient(TuyunProperties tuyunProperties,
                                  PictureVectorProperties vectorProperties,
                                  LocalGalleryAssetResolver localGalleryAssetResolver,
                                  AiHttpClient httpClient) {
        this.tuyunProperties = tuyunProperties;
        this.vectorProperties = vectorProperties;
        this.localGalleryAssetResolver = localGalleryAssetResolver;
        this.httpClient = httpClient;
    }

    /**
     * 将图片像素编码为当前模型版本的向量。
     *
     * @param picture 图片实体
     * @return 向量、来源哈希和模型版本
     */
    public PictureEmbeddingResult embedPicture(Picture picture) {
        if (picture == null || picture.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片信息不能为空");
        }
        if (StrUtil.isBlank(picture.getUrl())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片地址不能为空");
        }
        List<Double> embedding = embedMultimodalContent("image", resolvePictureInput(picture.getUrl()));
        PictureEmbeddingResult result = new PictureEmbeddingResult();
        result.setEmbedding(embedding);
        result.setSourceHash(sourceHash(picture));
        result.setModelVersion(vectorProperties.getModelVersion());
        result.setRevision(picture.getRevision());
        return result;
    }

    /**
     * 将中文画面描述编码到与图片相同的多模态向量空间。
     *
     * @param text 查询文本
     * @return 1536 维向量
     */
    public List<Double> embedText(String text) {
        if (StrUtil.isBlank(text)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "画面描述不能为空");
        }
        String value = text.length() > 6000 ? text.substring(0, 6000) : text;
        return embedMultimodalContent("text", value);
    }

    /**
     * 为一次性参考图生成像素向量，不保存图片，也不写入向量表。
     *
     * @param file 参考图
     * @return 图片像素向量
     */
    public List<Double> embedReferenceImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参考图不能为空");
        }
        if (file.getSize() > tuyunProperties.getUpload().getFileMaxSize()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参考图超过大小限制");
        }
        String contentType = file.getContentType();
        if (StrUtil.isBlank(contentType) || !contentType.toLowerCase().startsWith("image/")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参考图必须是图片");
        }
        try {
            String dataUrl = "data:" + contentType + ";base64,"
                    + Base64.getEncoder().encodeToString(file.getBytes());
            return embedMultimodalContent("image", dataUrl);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("临时参考图读取失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "参考图读取失败");
        }
    }

    /**
     * 只把视觉内容字段纳入哈希；标签、分类和简介属于关系数据，
     * 修改它们不应触发像素向量重算。
     */
    public String sourceHash(Picture picture) {
        if (picture == null || picture.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片信息不能为空");
        }
        String canonical = safe(picture.getUrl()) + "|"
                + safe(picture.getThumbnailUrl()) + "|"
                + String.valueOf(picture.getPicSize()) + "|"
                + String.valueOf(picture.getPicWidth()) + "|"
                + String.valueOf(picture.getPicHeight()) + "|"
                + safe(picture.getPicFormat());
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                builder.append(String.format("%02x", value & 0xff));
            }
            return builder.toString();
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片内容哈希计算失败");
        }
    }

    private String resolvePictureInput(String url) {
        if (StrUtil.isBlank(url)) throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片地址不能为空");
        String normalized = url.trim();
        if (normalized.startsWith("http://") || normalized.startsWith("https://") || normalized.startsWith("data:")) {
            return normalized;
        }
        TuyunProperties.MultimodalEmbedding config = tuyunProperties.getAi().getMultimodalEmbedding();
        String localDataUrl = loadLocalAssetAsDataUrl(normalized);
        if (localDataUrl != null) return localDataUrl;
        if (StrUtil.isNotBlank(config.getPublicAssetBaseUrl())) {
            return StrUtil.removeSuffix(config.getPublicAssetBaseUrl().trim(), "/")
                    + (normalized.startsWith("/") ? normalized : "/" + normalized);
        }
        throw new BusinessException(ErrorCode.OPERATION_ERROR, "相对图片地址无法转为模型可读取的公开地址");
    }

    private String loadLocalAssetAsDataUrl(String url) {
        if (StrUtil.isBlank(url) || !url.startsWith("/")) return null;
        try {
            Path file = localGalleryAssetResolver.resolve(url);
            if (file == null) return null;
            return "data:" + imageMimeType(url) + ";base64,"
                    + Base64.getEncoder().encodeToString(Files.readAllBytes(file));
        } catch (Exception e) {
            log.warn("读取本地图片用于多模态向量失败，url={}，error={}", url, e.getMessage());
            return null;
        }
    }

    private String imageMimeType(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    private List<Double> embedMultimodalContent(String modality, String value) {
        TuyunProperties.MultimodalEmbedding config = tuyunProperties.getAi().getMultimodalEmbedding();
        if (config == null || StrUtil.isBlank(config.getBaseUrl()) || StrUtil.isBlank(config.getApiKey())
                || StrUtil.isBlank(config.getModel())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量模型未配置");
        }
        if (config.getDimensions() != vectorProperties.getDimensions()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量维度配置不一致");
        }
        if (!config.getModel().trim().equals(vectorProperties.getModelVersion().trim())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量模型版本配置不一致");
        }

        Map<String, Object> content = new LinkedHashMap<>();
        content.put(modality, value);
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("contents", Collections.singletonList(content));
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("dimension", config.getDimensions());
        parameters.put("output_type", "dense");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModel());
        body.put("input", input);
        body.put("parameters", parameters);

        String endpoint = buildEndpoint(config.getBaseUrl());
        try {
            String responseBody = httpClient.postJson(
                    endpoint, config.getApiKey(), JSONUtil.toJsonStr(body), 120000);
            JSONObject root = JSONUtil.parseObj(responseBody);
            JSONObject output = root.getJSONObject("output");
            JSONArray embeddings = output == null ? null : output.getJSONArray("embeddings");
            if (CollUtil.isEmpty(embeddings)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量模型未返回结果");
            }
            JSONObject first = embeddings.getJSONObject(0);
            JSONArray values = first == null ? null : first.getJSONArray("embedding");
            if (values == null || values.isEmpty()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量为空");
            }
            List<Double> vector = new ArrayList<>(values.size());
            for (int i = 0; i < values.size(); i++) {
                Double number = values.getDouble(i);
                if (number == null || number.isNaN() || number.isInfinite()) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量包含非法数值");
                }
                vector.add(number);
            }
            validateDimensions(vector, config.getDimensions());
            return vector;
        } catch (BusinessException e) {
            throw e;
        } catch (AiHttpException e) {
            log.error("多模态向量模型调用失败，status={}", e.getStatusCode());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量生成失败");
        } catch (Exception e) {
            log.error("多模态向量模型请求异常", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "多模态向量生成失败");
        }
    }

    private String buildEndpoint(String baseUrl) {
        String base = StrUtil.removeSuffix(baseUrl.trim(), "/");
        if (base.endsWith(MULTIMODAL_EMBEDDING_PATH)) {
            return base;
        }
        return base + MULTIMODAL_EMBEDDING_PATH;
    }

    private void validateDimensions(List<Double> vector, int expected) {
        if (vector == null || vector.size() != expected) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,
                    "多模态向量维度不是 " + expected);
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}