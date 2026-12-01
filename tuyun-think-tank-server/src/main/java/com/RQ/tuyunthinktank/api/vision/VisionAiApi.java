package com.RQ.tuyunthinktank.api.vision;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.api.vision.model.PictureRecognitionResult;
import com.RQ.tuyunthinktank.api.vision.model.PictureSafetyResult;
import com.RQ.tuyunthinktank.config.CosClientConfig;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.model.enums.PictureRiskLevelEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Base64;
import java.util.Locale;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * description: 使用多模态对话模型完成图片识别和内容安全检测
 *
 * @author richdu
 * @date 2026/11/27 16:20
 */
@Slf4j
@Component
public class VisionAiApi {

    @Resource
    private TuyunProperties tuyunProperties;

    @Resource
    private CosClientConfig cosClientConfig;

    /**
     * 一次调用同时识别图片简介、标签和建议分类
     *
     * @param imageUrl 图片地址
     * @return 识别结果
     */
    public PictureRecognitionResult recognizePicture(String imageUrl) {
        String prompt = "你是专业图片内容分析器。阅读图片后只输出 JSON，不要输出 Markdown 或解释。"
                + "JSON 格式固定为 {\"description\":\"一句不超过80字的中文简介\","
                + "\"tags\":[\"3到6个简短中文标签\"],\"category\":\"一个简短中文分类\"}。"
                + "标签描述可见主体、场景、氛围和用途，避免空泛词。";
        String content = callVisionModel(imageUrl, prompt, 1600);
        JSONObject json = parseJsonObject(content);
        PictureRecognitionResult result = new PictureRecognitionResult();
        result.setDescription(limitText(json.getStr("description"), 500));
        result.setCategory(limitText(json.getStr("category"), 64));
        result.setTags(parseTags(json.get("tags")));
        if (StrUtil.isBlank(result.getDescription()) || CollUtil.isEmpty(result.getTags())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 识别结果不完整，请重试");
        }
        return result;
    }

    /**
     * 检测图片内容风险，只有 LOW 允许自动通过
     *
     * @param imageUrl 图片地址
     * @return 安全检测结果
     */
    public PictureSafetyResult detectPictureSafety(String imageUrl) {
        String prompt = "你是图库内容安全审核器。检查图片是否包含色情裸露、暴力血腥、违法犯罪、仇恨歧视、"
                + "危险行为、个人隐私泄露或其他不适合公开展示的内容。只输出 JSON，不要输出 Markdown 或解释。"
                + "JSON 格式固定为 {\"riskLevel\":\"LOW|MEDIUM|HIGH\","
                + "\"riskReason\":\"不超过120字的中文原因\",\"safe\":true,"
                + "\"categories\":[\"命中的风险类别，没有则为空数组\"]}。"
                + "LOW 表示可自动通过，MEDIUM 表示需要人工复核，HIGH 表示明显高风险。";
        String content = callVisionModel(imageUrl, prompt, 1800);
        JSONObject json = parseJsonObject(content);
        PictureRiskLevelEnum riskLevel = PictureRiskLevelEnum.fromValue(json.getStr("riskLevel"));
        if (PictureRiskLevelEnum.UNKNOWN == riskLevel) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 安全检测结果无法识别");
        }
        PictureSafetyResult result = new PictureSafetyResult();
        result.setRiskLevel(riskLevel.getValue());
        result.setRiskReason(limitText(json.getStr("riskReason"), 500));
        result.setSafe(PictureRiskLevelEnum.LOW == riskLevel);
        result.setCategories(parseTags(json.get("categories")));
        return result;
    }

    /**
     * 对多张有权查看的项目图片做一次视觉比较问答。
     */
    public String answerAboutPictures(java.util.List<String> imageUrls, String question) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "没有可查看的图片");
        }
        java.util.List<String> safeUrls = new ArrayList<>();
        for (String imageUrl : imageUrls.subList(0, Math.min(4, imageUrls.size()))) {
            safeUrls.add(resolveImageInput(imageUrl));
        }
        String prompt = "请比较这些图片并回答用户问题。只依据图片中实际可见的内容，不要臆测。"
                + (StrUtil.isBlank(question) ? "" : "用户问题：" + question);
        TuyunProperties.Chat primary = tuyunProperties.getAi().getChat();
        try {
            return callVisionContent(primary.getBaseUrl(), primary.getApiKey(), primary.getModel(), safeUrls, prompt);
        } catch (BusinessException primaryError) {
            TuyunProperties.VisionFallback fallback = tuyunProperties.getAi().getVisionFallback();
            if (fallback == null || StrUtil.isBlank(fallback.getBaseUrl())
                    || StrUtil.isBlank(fallback.getApiKey()) || StrUtil.isBlank(fallback.getModel())) {
                throw primaryError;
            }
            return callVisionContent(fallback.getBaseUrl(), fallback.getApiKey(), fallback.getModel(), safeUrls, prompt);
        }
    }

    private String callVisionModel(String imageUrl, String prompt, int maxTokens) {
        imageUrl = resolveImageInput(imageUrl);
        TuyunProperties.Chat primary = tuyunProperties.getAi().getChat();
        try {
            return callVisionModelWith(primary.getBaseUrl(), primary.getApiKey(), primary.getModel(),
                    imageUrl, prompt, maxTokens);
        } catch (BusinessException primaryError) {
            log.warn("DeepSeek 视觉中转站调用失败，尝试阿里云百炼视觉模型: {}", primaryError.getMessage());
            TuyunProperties.VisionFallback fallback = tuyunProperties.getAi().getVisionFallback();
            if (fallback == null || StrUtil.isBlank(fallback.getBaseUrl())
                    || StrUtil.isBlank(fallback.getApiKey()) || StrUtil.isBlank(fallback.getModel())) {
                throw primaryError;
            }
            try {
                return callVisionModelWith(fallback.getBaseUrl(), fallback.getApiKey(), fallback.getModel(),
                        imageUrl, prompt, maxTokens);
            } catch (BusinessException fallbackError) {
                log.error("阿里云百炼视觉模型也调用失败: {}", fallbackError.getMessage());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 图片分析失败");
            }
        }
    }

    private String callVisionContent(String baseUrl, String apiKey, String model,
                                     java.util.List<String> imageUrls, String prompt) {
        if (StrUtil.isBlank(apiKey) || StrUtil.isBlank(baseUrl) || StrUtil.isBlank(model)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 服务未配置");
        }
        java.util.List<Map<String, Object>> content = new java.util.ArrayList<>();
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("type", "text"); textPart.put("text", prompt); content.add(textPart);
        for (String imageUrl : imageUrls) {
            Map<String, Object> imagePart = new LinkedHashMap<>();
            imagePart.put("type", "image_url");
            imagePart.put("image_url", Map.of("url", imageUrl));
            content.add(imagePart);
        }
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "user"); message.put("content", content);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model); body.put("messages", List.of(message));
        body.put("max_tokens", 1200); body.put("temperature", 0.1D);
        String endpoint = StrUtil.removeSuffix(baseUrl, "/") + "/chat/completions";
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + apiKey)
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(JSONUtil.toJsonStr(body)).timeout(60000).execute()) {
            if (!response.isOk()) throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 图片比较失败");
            JSONObject root = JSONUtil.parseObj(response.body());
            JSONArray choices = root.getJSONArray("choices");
            if (CollUtil.isEmpty(choices)) throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 未返回比较结果");
            JSONObject messageObject = choices.getJSONObject(0).getJSONObject("message");
            String answer = messageObject == null ? null : messageObject.getStr("content");
            if (StrUtil.isBlank(answer)) throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 未返回有效比较结果");
            return answer;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("视觉比较请求异常，model={}", model, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 图片比较失败");
        }
    }

    private String callVisionModelWith(String baseUrl, String apiKey, String model,
                                       String imageUrl, String prompt, int maxTokens) {
        if (StrUtil.isBlank(apiKey) || StrUtil.isBlank(baseUrl) || StrUtil.isBlank(model)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 服务未配置");
        }

        Map<String, Object> imagePart = new LinkedHashMap<>();
        imagePart.put("type", "image_url");
        imagePart.put("image_url", Map.of("url", imageUrl));
        Map<String, Object> textPart = new LinkedHashMap<>();
        textPart.put("type", "text");
        textPart.put("text", prompt);
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "user");
        message.put("content", List.of(textPart, imagePart));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(message));
        body.put("max_tokens", maxTokens);
        body.put("temperature", 0.1D);

        String endpoint = StrUtil.removeSuffix(baseUrl, "/") + "/chat/completions";
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + apiKey)
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(JSONUtil.toJsonStr(body))
                .timeout(60000)
                .execute()) {
            if (!response.isOk()) {
                log.error("视觉模型调用失败，model={}, status={}", model, response.getStatus());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 图片分析失败");
            }
            JSONObject root = JSONUtil.parseObj(response.body());
            JSONArray choices = root.getJSONArray("choices");
            if (CollUtil.isEmpty(choices)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 未返回分析结果");
            }
            JSONObject messageObject = choices.getJSONObject(0).getJSONObject("message");
            String content = messageObject == null ? null : messageObject.getStr("content");
            if (StrUtil.isBlank(content)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 未返回有效内容");
            }
            return content;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("视觉模型请求异常，model={}", model, e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 图片分析失败");
        }
    }

    private JSONObject parseJsonObject(String content) {
        String clean = content.replace("```json", "").replace("```", "").trim();
        int start = clean.indexOf('{');
        int end = clean.lastIndexOf('}');
        if (start < 0 || end <= start) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 返回格式错误");
        }
        try {
            return JSONUtil.parseObj(clean.substring(start, end + 1));
        } catch (Exception e) {
            log.warn("AI 返回 JSON 解析失败，content={}", content);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 返回格式错误");
        }
    }

    private List<String> parseTags(Object value) {
        List<String> tags = new ArrayList<>();
        if (value instanceof List<?>) {
            for (Object item : (List<?>) value) {
                addTag(tags, item == null ? null : String.valueOf(item));
            }
        } else if (value != null) {
            for (String item : StrUtil.split(String.valueOf(value), ',')) {
                addTag(tags, item);
            }
        }
        return tags;
    }

    private void addTag(List<String> tags, String value) {
        String tag = limitText(value, 32);
        if (StrUtil.isNotBlank(tag) && !tags.contains(tag) && tags.size() < 8) {
            tags.add(tag);
        }
    }

    private String limitText(String value, int maxLength) {
        if (StrUtil.isBlank(value)) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= maxLength ? trimmed : trimmed.substring(0, maxLength);
    }

    /**
     * 将图库中的相对图片地址转换为模型可读取的 data URL 或公开地址。
     * 本地开发环境没有 COS 公网域名时，仍然可以分析 /gallery 下的真实图片。
     */
    private String resolveImageInput(String imageUrl) {
        if (StrUtil.isBlank(imageUrl)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址不能为空");
        }
        String normalized = imageUrl.trim();
        if (normalized.startsWith("data:image/")) return normalized;
        if (normalized.startsWith("http://") || normalized.startsWith("https://")) {
            validateImageUrl(normalized);
            return normalized;
        }
        if (!normalized.startsWith("/")) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址格式错误");
        }
        TuyunProperties.MultimodalEmbedding config = tuyunProperties.getAi().getMultimodalEmbedding();
        String localDataUrl = loadLocalAssetAsDataUrl(normalized, config);
        if (localDataUrl != null) return localDataUrl;
        if (config != null && StrUtil.isNotBlank(config.getPublicAssetBaseUrl())) {
            String publicUrl = StrUtil.removeSuffix(config.getPublicAssetBaseUrl().trim(), "/") + normalized;
            validateImageUrl(publicUrl);
            return publicUrl;
        }
        throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址无法转换为模型可读取地址");
    }

    private String loadLocalAssetAsDataUrl(String url, TuyunProperties.MultimodalEmbedding config) {
        if (config == null || StrUtil.isBlank(config.getLocalAssetRoot())) return null;
        try {
            Path root = Paths.get(config.getLocalAssetRoot()).toAbsolutePath().normalize();
            Path file = root.resolve(url.substring(1).split("\\?")[0]).normalize();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) return null;
            return "data:" + imageMimeType(url) + ";base64,"
                    + Base64.getEncoder().encodeToString(Files.readAllBytes(file));
        } catch (Exception e) {
            log.warn("读取本地图片用于视觉分析失败，url={}，error={}", url, e.getMessage());
            return null;
        }
    }

    private String imageMimeType(String url) {
        String lower = url.toLowerCase(Locale.ROOT);
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".webp")) return "image/webp";
        return "image/jpeg";
    }

    private void validateImageUrl(String imageUrl) {
        if (StrUtil.isBlank(imageUrl)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址不能为空");
        }
        if (imageUrl.startsWith("data:image/")) return;
        String host = cosClientConfig.getHost();
        if (StrUtil.isBlank(host)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址无法校验");
        }
        try {
            String expectedHost = URI.create(host).getHost();
            String actualHost = URI.create(imageUrl).getHost();
            if (StrUtil.isBlank(expectedHost) || !expectedHost.equalsIgnoreCase(actualHost)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "仅支持分析本项目图片");
            }
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "图片地址格式错误");
        }
    }
}
