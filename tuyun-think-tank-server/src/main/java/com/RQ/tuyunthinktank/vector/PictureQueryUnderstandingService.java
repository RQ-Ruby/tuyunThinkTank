package com.RQ.tuyunthinktank.vector;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 把用户自然语言整理成视觉检索描述，再交给多模态向量模型编码。
 *
 * <p>主模型使用 DeepSeek 中转站，失败时回退阿里云百炼。任何配置缺失、
 * 超时、请求异常或返回内容不合法都静默使用用户原文，不把检索请求变成系统错误。</p>
 */
@Slf4j
@Service
public class PictureQueryUnderstandingService {

    private static final int MAX_FIELD_LENGTH = 200;
    private static final int MAX_EXCLUSIONS = 8;

    private final TuyunProperties tuyunProperties;
    private final PictureVectorProperties vectorProperties;

    public PictureQueryUnderstandingService(TuyunProperties tuyunProperties,
                                            PictureVectorProperties vectorProperties) {
        this.tuyunProperties = tuyunProperties;
        this.vectorProperties = vectorProperties;
    }

    /**
     * 返回用于多模态 embedding 的查询文本。模型不可用时始终返回原文。
     *
     * @param originalQuery 用户原始画面描述
     * @return 结构化视觉描述或原始画面描述
     */
    public String understand(String originalQuery) {
        if (StrUtil.isBlank(originalQuery)) {
            return originalQuery;
        }
        String query = originalQuery.trim();
        TuyunProperties.Ai ai = tuyunProperties == null ? null : tuyunProperties.getAi();
        if (ai == null) {
            return query;
        }

        String primaryQuery = tryUnderstand(ai.getChat(), "DeepSeek 中转站", query);
        if (primaryQuery != null) {
            return primaryQuery;
        }
        String fallbackQuery = tryUnderstand(ai.getVisionFallback(), "阿里云百炼", query);
        return fallbackQuery == null ? query : fallbackQuery;
    }

    private String tryUnderstand(TuyunProperties.Chat config, String provider, String query) {
        return config == null ? null : tryUnderstand(
                config.getBaseUrl(), config.getApiKey(), config.getModel(), provider, query);
    }

    private String tryUnderstand(TuyunProperties.VisionFallback config, String provider, String query) {
        return config == null ? null : tryUnderstand(
                config.getBaseUrl(), config.getApiKey(), config.getModel(), provider, query);
    }

    private String tryUnderstand(String baseUrl, String apiKey, String model,
                                 String provider, String query) {
        if (StrUtil.isBlank(baseUrl) || StrUtil.isBlank(apiKey) || StrUtil.isBlank(model)) {
            return null;
        }
        try {
            String content = callModel(baseUrl, apiKey, model, query);
            String structured = formatStructured(content);
            if (structured != null) {
                return structured;
            }
            log.warn("{}返回的画面描述结构不可用，继续尝试下一个模型", provider);
        } catch (Exception e) {
            log.warn("{}画面描述查询理解失败，继续尝试下一个模型: {}", provider, safeMessage(e));
        }
        return null;
    }

    /**
     * 调用 OpenAI-compatible Chat Completions。保留为包级方法，便于隔离网络做确定性测试。
     */
    String callModel(String baseUrl, String apiKey, String model, String query) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "user");
        message.put("content", buildPrompt(query));
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", List.of(message));
        body.put("stream", false);
        body.put("temperature", 0.1D);
        body.put("max_tokens", 600);

        String endpoint = buildChatEndpoint(baseUrl);
        int timeout = Math.max(1000, vectorProperties == null
                ? 8000 : vectorProperties.getQueryUnderstandingTimeoutMs());
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + apiKey)
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(JSONUtil.toJsonStr(body))
                .timeout(timeout)
                .execute()) {
            if (!response.isOk()) {
                throw new IllegalStateException("模型返回 HTTP " + response.getStatus());
            }
            JSONObject root = JSONUtil.parseObj(response.body());
            JSONArray choices = root.getJSONArray("choices");
            if (choices == null || choices.isEmpty()) {
                throw new IllegalStateException("模型未返回 choices");
            }
            JSONObject messageObject = choices.getJSONObject(0).getJSONObject("message");
            String content = messageObject == null ? null : messageObject.getStr("content");
            if (StrUtil.isBlank(content)) {
                throw new IllegalStateException("模型未返回有效内容");
            }
            return content;
        }
    }

    private String buildPrompt(String query) {
        return "你是专业图片检索查询解析器。把用户描述整理成用于多模态像素向量检索的结构化视觉描述。\n"
                + "只输出一个 JSON 对象，不要输出 Markdown、解释或额外文字。\n"
                + "JSON 字段固定为：subject、scene、lighting、colorTone、composition、aspectRatio、exclusions。\n"
                + "要求：\n"
                + "1. 只提炼画面中可见的主体、环境、光线、色调、构图和画幅，不补写品牌、人物身份或不可见信息。\n"
                + "2. 保留用户明确给出的数量、方向、材质、天气、空间关系和排除条件。\n"
                + "3. 每个文字字段简洁具体；没有信息时使用空字符串；exclusions 是没有排除项时的空数组。\n"
                + "4. 不要输出标签堆砌，不要写审核、入库、搜索实现或技术说明。\n"
                + "用户描述：" + query;
    }

    private String formatStructured(String content) {
        JSONObject json = parseJsonObject(content);
        if (json == null) {
            return null;
        }
        String subject = field(json, "subject");
        String scene = field(json, "scene");
        String lighting = field(json, "lighting");
        String colorTone = field(json, "colorTone");
        String composition = field(json, "composition");
        String aspectRatio = field(json, "aspectRatio");
        List<String> exclusions = exclusions(json.get("exclusions"));
        if (StrUtil.isBlank(subject) && StrUtil.isBlank(scene) && StrUtil.isBlank(lighting)
                && StrUtil.isBlank(colorTone) && StrUtil.isBlank(composition)
                && StrUtil.isBlank(aspectRatio)) {
            return null;
        }

        StringBuilder description = new StringBuilder();
        appendField(description, "主体", subject);
        appendField(description, "场景", scene);
        appendField(description, "光线", lighting);
        appendField(description, "色调", colorTone);
        appendField(description, "构图", composition);
        appendField(description, "画幅", aspectRatio);
        appendField(description, "排除项", exclusions.isEmpty() ? "无" : String.join("、", exclusions));
        return description.toString().trim();
    }

    private JSONObject parseJsonObject(String content) {
        if (StrUtil.isBlank(content)) {
            return null;
        }
        String value = content.trim();
        int start = value.indexOf('{');
        int end = value.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        try {
            return JSONUtil.parseObj(value.substring(start, end + 1));
        } catch (Exception e) {
            return null;
        }
    }

    private String field(JSONObject json, String key) {
        String value = json.getStr(key);
        if (StrUtil.isBlank(value)) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() <= MAX_FIELD_LENGTH ? trimmed : trimmed.substring(0, MAX_FIELD_LENGTH);
    }

    private List<String> exclusions(Object value) {
        List<String> result = new ArrayList<>();
        if (value instanceof Iterable<?>) {
            for (Object item : (Iterable<?>) value) {
                addExclusion(result, item == null ? null : String.valueOf(item));
            }
        } else if (value != null) {
            for (String item : StrUtil.split(String.valueOf(value), ',')) {
                addExclusion(result, item);
            }
        }
        return result;
    }

    private void addExclusion(List<String> result, String value) {
        if (StrUtil.isBlank(value) || result.size() >= MAX_EXCLUSIONS) {
            return;
        }
        String item = value.trim();
        item = item.length() <= MAX_FIELD_LENGTH ? item : item.substring(0, MAX_FIELD_LENGTH);
        if (!result.contains(item)) {
            result.add(item);
        }
    }

    private void appendField(StringBuilder description, String label, String value) {
        if (StrUtil.isNotBlank(value)) {
            description.append(label).append('：').append(value).append('\n');
        }
    }

    private String buildChatEndpoint(String baseUrl) {
        String base = StrUtil.removeSuffix(baseUrl.trim(), "/");
        return base.endsWith("/chat/completions") ? base : base + "/chat/completions";
    }

    private String safeMessage(Exception error) {
        String message = error == null ? null : error.getMessage();
        if (StrUtil.isBlank(message)) {
            return "未知错误";
        }
        return message.length() <= 160 ? message : message.substring(0, 160);
    }
}