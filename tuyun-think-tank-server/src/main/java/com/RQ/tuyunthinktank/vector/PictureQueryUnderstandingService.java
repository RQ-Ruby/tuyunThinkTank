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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 把用户自然语言整理成视觉检索计划，再交给多模态向量模型编码。
 *
 * <p>主模型使用 DeepSeek 中转站，失败时回退阿里云百炼。任何配置缺失、
 * 超时、请求异常或返回内容不合法都静默使用用户原文，不把检索请求变成系统错误。</p>
 */
@Slf4j
@Service
public class PictureQueryUnderstandingService {

    private static final int MAX_FIELD_LENGTH = 200;
    private static final int MAX_EXCLUSIONS = 8;
    private static final int MAX_KEYWORDS = 10;
    private static final int MAX_REQUIREMENTS = 8;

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
        PictureQueryPlan plan = understandPlan(originalQuery);
        return plan == null ? originalQuery : plan.getStructuredText();
    }

    /**
     * name: 生成图片检索计划
     * description: 把用户输入整理成结构化画面、关键词、必含条件和排除条件
     *
     * @author richdu
     * @date 2026/12/2 18:10
     * @param originalQuery 用户原始输入
     * @return {@link PictureQueryPlan}
     */
    public PictureQueryPlan understandPlan(String originalQuery) {
        if (StrUtil.isBlank(originalQuery)) {
            return fallbackPlan(originalQuery);
        }
        String query = originalQuery.trim();
        TuyunProperties.Ai ai = tuyunProperties == null ? null : tuyunProperties.getAi();
        if (ai == null) {
            return fallbackPlan(query);
        }

        PictureQueryPlan primaryPlan = tryUnderstand(ai.getChat(), "DeepSeek 中转站", query);
        if (primaryPlan != null) {
            return primaryPlan;
        }
        PictureQueryPlan fallbackPlan = tryUnderstand(ai.getVisionFallback(), "阿里云百炼", query);
        return fallbackPlan == null ? fallbackPlan(query) : fallbackPlan;
    }

    private PictureQueryPlan tryUnderstand(TuyunProperties.Chat config, String provider, String query) {
        return config == null ? null : tryUnderstand(
                config.getBaseUrl(), config.getApiKey(), config.getModel(), provider, query);
    }

    private PictureQueryPlan tryUnderstand(TuyunProperties.VisionFallback config, String provider, String query) {
        return config == null ? null : tryUnderstand(
                config.getBaseUrl(), config.getApiKey(), config.getModel(), provider, query);
    }

    private PictureQueryPlan tryUnderstand(String baseUrl, String apiKey, String model,
                                           String provider, String query) {
        if (StrUtil.isBlank(baseUrl) || StrUtil.isBlank(apiKey) || StrUtil.isBlank(model)) {
            return null;
        }
        try {
            String content = callModel(baseUrl, apiKey, model, query);
            PictureQueryPlan plan = parsePlan(content, query);
            if (plan != null) {
                return plan;
            }
            log.warn("{}返回的画面检索计划不可用，继续尝试下一个模型", provider);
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
        body.put("max_tokens", 800);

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
        return "你是专业图片检索查询解析器。把用户描述整理成用于多模态图片检索的查询计划。\n"
                + "只输出一个 JSON 对象，不要输出 Markdown、解释或额外文字。\n"
                + "JSON 字段固定为：subject、scene、lighting、colorTone、composition、aspectRatio、exclusions、keywords、visualQueries、mustInclude、avoid。\n"
                + "要求：\n"
                + "1. 只提炼画面中可见的主体、环境、光线、色调、构图和画幅，不补写品牌、人物身份或不可见信息。\n"
                + "2. 保留用户明确给出的数量、方向、材质、天气、空间关系和排除条件。\n"
                + "3. keywords 用于名称、简介和标签召回，最多 8 个。必须保留用户原词，只补充与用户描述直接相关的同义词或视觉属性，不添加用户没有表达的对象、颜色或场景。\n"
                + "4. visualQueries 生成 1 到 3 条用于图片向量召回的短描述。每条都完整表达同一个检索需求，不新增约束，不使用固定对象或颜色模板。\n"
                + "5. mustInclude 只填写用户明确要求必须出现的视觉条件；avoid 只填写用户明确排斥的条件。没有时都使用空数组。\n"
                + "6. 用户描述了哪类视觉属性，就填写对应字段。组合条件同时填写多个字段，各字段保持同等忠实，不自行增加优先级。\n"
                + "7. 每个文字字段简洁具体；没有信息时使用空字符串。\n"
                + "8. 不要输出标签堆砌，不要写审核、入库、搜索实现或技术说明。\n"
                + "用户描述：" + query;
    }

    private PictureQueryPlan parsePlan(String content, String originalQuery) {
        JSONObject json = parseJsonObject(content);
        if (json == null) {
            return null;
        }
        PictureQueryPlan plan = new PictureQueryPlan();
        plan.setOriginalQuery(originalQuery);
        plan.setSubject(field(json, "subject"));
        plan.setScene(field(json, "scene"));
        plan.setLighting(field(json, "lighting"));
        plan.setColorTone(field(json, "colorTone"));
        plan.setComposition(field(json, "composition"));
        plan.setAspectRatio(field(json, "aspectRatio"));
        plan.setExclusions(exclusions(json.get("exclusions")));
        plan.setKeywords(stringList(json.get("keywords"), MAX_KEYWORDS));
        plan.setVisualQueries(stringList(json.get("visualQueries"), 3));
        plan.setMustInclude(stringList(json.get("mustInclude"), MAX_REQUIREMENTS));
        plan.setAvoid(stringList(json.get("avoid"), MAX_REQUIREMENTS));
        if (StrUtil.isBlank(plan.getSubject()) && StrUtil.isBlank(plan.getScene())
                && StrUtil.isBlank(plan.getLighting()) && StrUtil.isBlank(plan.getColorTone())
                && StrUtil.isBlank(plan.getComposition()) && StrUtil.isBlank(plan.getAspectRatio())) {
            return null;
        }
        plan.setStructuredText(buildStructuredText(plan));
        return plan;
    }

    private PictureQueryPlan fallbackPlan(String query) {
        PictureQueryPlan plan = new PictureQueryPlan();
        String value = StrUtil.blankToDefault(query, "");
        plan.setOriginalQuery(value);
        plan.setStructuredText(value);
        if (StrUtil.isNotBlank(value)) {
            plan.setKeywords(new ArrayList<>(Set.of(value)));
            plan.setMustInclude(new ArrayList<>(Set.of(value)));
        }
        return plan;
    }

    private String buildStructuredText(PictureQueryPlan plan) {
        StringBuilder description = new StringBuilder();
        appendField(description, "主体", plan.getSubject());
        appendField(description, "场景", plan.getScene());
        appendField(description, "光线", plan.getLighting());
        appendField(description, "色调", plan.getColorTone());
        appendField(description, "构图", plan.getComposition());
        appendField(description, "画幅", plan.getAspectRatio());
        appendField(description, "必含", plan.getMustInclude().isEmpty() ? null : String.join("、", plan.getMustInclude()));
        LinkedHashSet<String> exclusions = new LinkedHashSet<>(plan.getExclusions());
        exclusions.addAll(plan.getAvoid());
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

    private List<String> stringList(Object value, int maxSize) {
        List<String> result = new ArrayList<>();
        if (value instanceof Iterable<?>) {
            for (Object item : (Iterable<?>) value) {
                addUnique(result, item == null ? null : String.valueOf(item), maxSize);
            }
        } else if (value != null) {
            for (String item : StrUtil.split(String.valueOf(value), ',')) {
                addUnique(result, item, maxSize);
            }
        }
        return result;
    }

    private List<String> exclusions(Object value) {
        return stringList(value, MAX_EXCLUSIONS);
    }

    private void addUnique(List<String> result, String value, int maxSize) {
        if (StrUtil.isBlank(value) || result.size() >= maxSize) {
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
