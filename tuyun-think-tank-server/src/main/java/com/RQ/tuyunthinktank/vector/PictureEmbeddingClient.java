package com.RQ.tuyunthinktank.vector;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.api.vision.VisionAiApi;
import com.RQ.tuyunthinktank.api.vision.model.PictureRecognitionResult;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.model.entity.Picture;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 图片描述向量编码器。
 *
 * <p>图片先用现有视觉模型生成中文画面描述，再把描述、标题、标签、分类和简介
 * 交给 text-embedding-v4。图片和查询文字使用同一个文本向量空间，因此可以比较；
 * 但这不是像素级多模态向量，结果准确度受视觉描述质量影响。</p>
 */
@Slf4j
@Component
public class PictureEmbeddingClient {

    private static final String DEFAULT_DESCRIPTION_PROMPT =
            "你是专业图片内容分析器。阅读图片后只输出 JSON，不要输出 Markdown 或解释。"
                    + "JSON 格式固定为 {\"description\":\"一句不超过120字的中文画面描述\"}。"
                    + "描述要包含主体、场景、动作、颜色、构图和氛围，不要推测看不见的信息。";

    @Resource
    private VisionAiApi visionAiApi;

    @Resource
    private TuyunProperties tuyunProperties;

    @Resource
    private PictureVectorProperties vectorProperties;

    /**
     * 将图片转换为描述向量。
     *
     * @param picture 图片实体
     * @return 向量、来源哈希和模型版本
     */
    public PictureEmbeddingResult embedPicture(Picture picture) {
        if (picture == null || picture.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片信息不能为空");
        }
        PictureRecognitionResult recognition = visionAiApi.recognizePicture(picture.getUrl());
        String description = recognition == null ? null : recognition.getDescription();
        if (StrUtil.isBlank(description)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "视觉模型未返回画面描述");
        }

        String text = buildPictureEmbeddingText(picture, description);
        PictureEmbeddingResult result = new PictureEmbeddingResult();
        result.setDescription(description);
        result.setEmbedding(embedText(text));
        result.setSourceHash(sourceHash(picture));
        result.setModelVersion(vectorProperties.getModelVersion());
        result.setRevision(picture.getRevision());
        return result;
    }

    /**
     * 将中文文本编码为与图片描述向量可比较的向量。
     *
     * @param text 文本
     * @return 1536 维向量
     */
    public List<Double> embedText(String text) {
        if (StrUtil.isBlank(text)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "向量文本不能为空");
        }
        if (text.length() > 6000) {
            text = text.substring(0, 6000);
        }
        TuyunProperties.Embedding embedding = tuyunProperties.getAi().getEmbedding();
        if (embedding == null || StrUtil.isBlank(embedding.getApiKey())
                || StrUtil.isBlank(embedding.getBaseUrl()) || StrUtil.isBlank(embedding.getModel())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "文本向量模型未配置");
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", embedding.getModel());
        body.put("input", text);
        body.put("dimensions", vectorProperties.getDimensions());
        String endpoint = StrUtil.removeSuffix(embedding.getBaseUrl(), "/") + "/embeddings";
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + embedding.getApiKey())
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(JSONUtil.toJsonStr(body))
                .timeout(60000)
                .execute()) {
            if (!response.isOk()) {
                log.error("文本向量模型调用失败，status={}", response.getStatus());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "文本向量生成失败");
            }
            JSONObject root = JSONUtil.parseObj(response.body());
            JSONArray data = root.getJSONArray("data");
            if (CollUtil.isEmpty(data)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "文本向量模型未返回结果");
            }
            JSONObject first = data.getJSONObject(0);
            JSONArray values = first == null ? null : first.getJSONArray("embedding");
            if (values == null || values.isEmpty()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "文本向量为空");
            }
            List<Double> vector = new ArrayList<>(values.size());
            for (int i = 0; i < values.size(); i++) {
                Double value = values.getDouble(i);
                if (value == null || value.isNaN() || value.isInfinite()) {
                    throw new BusinessException(ErrorCode.OPERATION_ERROR, "文本向量包含非法数值");
                }
                vector.add(value);
            }
            validateDimensions(vector);
            return vector;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("文本向量模型请求异常", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "文本向量生成失败");
        }
    }

    /**
     * 为一次性参考图生成描述向量，不保存图片，也不写入向量表。
     *
     * @param file 参考图
     * @return 描述向量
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
            String description = describeReferenceImage(dataUrl);
            return embedText("画面描述：" + description);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("参考图向量生成异常", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "参考图分析失败");
        }
    }

    /**
     * 计算图片内容哈希。修订号不参与哈希，避免仅改标签顺序变化时无条件重算。
     *
     * @param picture 图片
     * @return SHA-256 十六进制哈希
     */
    public String sourceHash(Picture picture) {
        if (picture == null || picture.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片信息不能为空");
        }
        // 只把视觉内容相关字段纳入哈希；标签、分类和简介属于图数据库关系，
        // 修改它们不应触发图片向量重算。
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

    private String buildPictureEmbeddingText(Picture picture, String description) {
        // 向量只表达画面内容，避免仅改标签或分类时重新调用模型。
        return "画面描述：" + safe(description);
    }

    private void validateDimensions(List<Double> vector) {
        if (vector == null || vector.size() != vectorProperties.getDimensions()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR,
                    "文本向量维度不是 " + vectorProperties.getDimensions());
        }
    }

    private String describeReferenceImage(String imageUrl) {
        TuyunProperties.Chat chat = tuyunProperties.getAi().getChat();
        if (chat == null || StrUtil.isBlank(chat.getApiKey()) || StrUtil.isBlank(chat.getBaseUrl())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "视觉模型未配置");
        }

        Map<String, Object> imagePart = new LinkedHashMap<>();
        imagePart.put("type", "image_url");
        Map<String, Object> imageUrlPart = new LinkedHashMap<>();
        imageUrlPart.put("url", imageUrl);
        imagePart.put("image_url", imageUrlPart);
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("type", "text");
        textPart.put("text", DEFAULT_DESCRIPTION_PROMPT);
        List<Map<String, Object>> content = new ArrayList<>();
        content.add(textPart);
        content.add(imagePart);
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "user");
        message.put("content", content);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", chat.getModel());
        body.put("messages", Collections.singletonList(message));
        body.put("max_tokens", 800);
        body.put("temperature", 0.1D);

        String endpoint = StrUtil.removeSuffix(chat.getBaseUrl(), "/") + "/chat/completions";
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + chat.getApiKey())
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(JSONUtil.toJsonStr(body))
                .timeout(60000)
                .execute()) {
            if (!response.isOk()) {
                log.error("视觉模型分析参考图失败，status={}", response.getStatus());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "参考图分析失败");
            }
            JSONObject root = JSONUtil.parseObj(response.body());
            JSONArray choices = root.getJSONArray("choices");
            if (CollUtil.isEmpty(choices)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "视觉模型未返回结果");
            }
            JSONObject messageObject = choices.getJSONObject(0).getJSONObject("message");
            String contentText = messageObject == null ? null : messageObject.getStr("content");
            return parseDescription(contentText);
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("视觉模型分析参考图异常", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "参考图分析失败");
        }
    }

    private String parseDescription(String content) {
        if (StrUtil.isBlank(content)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "视觉模型未返回描述");
        }
        String clean = content.replace("```json", "").replace("```", "").trim();
        int start = clean.indexOf('{');
        int end = clean.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "视觉模型返回格式错误");
        }
        JSONObject json = JSONUtil.parseObj(clean.substring(start, end + 1));
        String description = json.getStr("description");
        if (StrUtil.isBlank(description)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "视觉模型未返回画面描述");
        }
        return description.trim();
    }

    private List<String> parseTags(String tags) {
        if (StrUtil.isBlank(tags)) {
            return new ArrayList<>();
        }
        try {
            List<String> parsed = JSONUtil.toList(tags, String.class);
            List<String> result = new ArrayList<>();
            if (parsed != null) {
                for (String tag : parsed) {
                    if (StrUtil.isNotBlank(tag) && !result.contains(tag.trim())) {
                        result.add(tag.trim());
                    }
                }
            }
            return result;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}