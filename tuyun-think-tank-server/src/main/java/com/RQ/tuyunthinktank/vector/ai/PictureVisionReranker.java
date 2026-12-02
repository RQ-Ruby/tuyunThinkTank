package com.RQ.tuyunthinktank.vector.ai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.common.LocalGalleryAssetResolver;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * description: 让视觉大模型对多路召回的候选图片做最终画面复核和权重排序
 *
 * @author richdu
 * @date 2026/12/2 18:10
 */
@Slf4j
@Component
public class PictureVisionReranker {

    private static final int MAX_IMAGE_EDGE = 480;
    private static final Pattern JSON_ARRAY_PATTERN = Pattern.compile("\\[[\\s\\S]*]");

    @Resource
    private TuyunProperties tuyunProperties;

    @Resource
    private LocalGalleryAssetResolver localGalleryAssetResolver;

    /**
     * name: 视觉复核候选图片
     * description: 把用户查询和候选图片一起交给视觉大模型，返回图片编号与零到一百分的匹配度
     *
     * @author richdu
     * @date 2026/12/2 18:10
     * @param query 用户原始检索意图
     * @param structuredQuery 结构化画面描述
     * @param pictures 候选图片
     * @param timeoutMs 请求超时时间
     * @return 图片编号到匹配分的映射
     */
    public Map<Long, Double> score(String query, String structuredQuery,
                                   List<PictureVO> pictures, int timeoutMs) {
        if (CollUtil.isEmpty(pictures)) {
            return new LinkedHashMap<>();
        }
        TuyunProperties.VisionFallback config = requireConfig();
        List<PictureVO> includedPictures = new ArrayList<>();
        List<Map<String, Object>> imageContents = new ArrayList<>();
        for (PictureVO picture : pictures) {
            try {
                String imageInput = resolveImageInput(picture);
                includedPictures.add(picture);
                imageContents.add(textContent("候选 " + includedPictures.size() + "："
                        + StrUtil.blankToDefault(picture.getName(), "")));
                imageContents.add(imageContent(imageInput));
            } catch (Exception e) {
                log.warn("AI 视觉复核跳过无法读取的候选图片，pictureId={}，error={}",
                        picture == null ? null : picture.getId(), e.getMessage());
            }
        }
        if (includedPictures.isEmpty()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "没有可读取的候选图片");
        }
        List<Map<String, Object>> content = new ArrayList<>();
        content.add(textContent(buildPrompt(query, structuredQuery, includedPictures.size())));
        content.addAll(imageContents);

        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", "user");
        message.put("content", content);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModel());
        body.put("messages", List.of(message));
        body.put("temperature", 0D);
        body.put("max_tokens", 1600);
        body.put("stream", false);

        String endpoint = buildChatEndpoint(config.getBaseUrl());
        try (HttpResponse response = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + config.getApiKey())
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(JSONUtil.toJsonStr(body))
                .timeout(Math.max(5000, timeoutMs))
                .execute()) {
            if (!response.isOk()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "AI 视觉复核服务返回 HTTP " + response.getStatus());
            }
            String result = readMessageContent(response.body());
            Map<Long, Double> scores = parseScores(result, includedPictures);
            if (scores.isEmpty()) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 视觉复核未返回有效评分");
            }
            return scores;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 视觉复核请求失败");
        }
    }

    private TuyunProperties.VisionFallback requireConfig() {
        TuyunProperties.VisionFallback config = tuyunProperties == null || tuyunProperties.getAi() == null
                ? null : tuyunProperties.getAi().getVisionFallback();
        if (config == null || StrUtil.isBlank(config.getBaseUrl())
                || StrUtil.isBlank(config.getApiKey()) || StrUtil.isBlank(config.getModel())) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 视觉复核模型未配置");
        }
        return config;
    }

    private String buildPrompt(String query, String structuredQuery, int count) {
        return "你是图库检索视觉裁判。用户输入：" + query + "\n"
                + "结构化检索意图：" + StrUtil.blankToDefault(structuredQuery, query) + "\n"
                + "请逐张判断候选图片是否符合用户要求。颜色查询优先判断主色调和颜色占比；"
                + "主体查询优先判断主体是否清楚出现；组合查询需要同时满足。颜色或主体明显不符合时必须给低分，不要因为场景相似或图片好看而提高分数。\n"
                + "候选图片共 " + count + " 张，编号从 1 到 " + count + "。\n"
                + "只输出 JSON 数组，每项包含 index 和 score。score 范围 0 到 100，"
                + "0 表示完全不符合，100 表示完全符合。不要输出解释、Markdown 或额外文字。";
    }

    private Map<String, Object> textContent(String text) {
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("type", "text");
        content.put("text", text);
        return content;
    }

    private Map<String, Object> imageContent(String url) {
        Map<String, Object> imageUrl = new LinkedHashMap<>();
        imageUrl.put("url", url);
        Map<String, Object> content = new LinkedHashMap<>();
        content.put("type", "image_url");
        content.put("image_url", imageUrl);
        return content;
    }

    private String resolveImageInput(PictureVO picture) {
        if (picture == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "候选图片不能为空");
        }
        String url = StrUtil.blankToDefault(picture.getThumbnailUrl(), picture.getUrl());
        if (StrUtil.isBlank(url)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "候选图片地址不能为空");
        }
        if (url.startsWith("data:")) {
            return url;
        }
        Path localFile = localGalleryAssetResolver.resolve(url);
        if (localFile != null) {
            return toDataUrl(localFile);
        }
        if (url.startsWith("http://") || url.startsWith("https://")) {
            return url;
        }
        TuyunProperties.MultimodalEmbedding config = tuyunProperties.getAi().getMultimodalEmbedding();
        if (config != null && StrUtil.isNotBlank(config.getPublicAssetBaseUrl())) {
            return StrUtil.removeSuffix(config.getPublicAssetBaseUrl().trim(), "/")
                    + (url.startsWith("/") ? url : "/" + url);
        }
        throw new BusinessException(ErrorCode.OPERATION_ERROR, "候选图片无法转为视觉模型可读取地址");
    }

    private String toDataUrl(Path file) {
        try {
            BufferedImage source = ImageIO.read(file.toFile());
            if (source == null) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "候选图片无法解码");
            }
            BufferedImage scaled = scale(source);
            BufferedImage rgb = new BufferedImage(scaled.getWidth(), scaled.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = rgb.createGraphics();
            try {
                graphics.drawImage(scaled, 0, 0, java.awt.Color.WHITE, null);
            } finally {
                graphics.dispose();
            }
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            if (!ImageIO.write(rgb, "jpg", output)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "候选图片缩略图生成失败");
            }
            return "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "候选图片缩略图读取失败");
        }
    }

    private BufferedImage scale(BufferedImage source) {
        int width = source.getWidth();
        int height = source.getHeight();
        double ratio = Math.min(1D, (double) MAX_IMAGE_EDGE / Math.max(width, height));
        int targetWidth = Math.max(1, (int) Math.round(width * ratio));
        int targetHeight = Math.max(1, (int) Math.round(height * ratio));
        BufferedImage result = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = result.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
        } finally {
            graphics.dispose();
        }
        return result;
    }

    private String readMessageContent(String body) {
        JSONObject root = JSONUtil.parseObj(body);
        JSONArray choices = root.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 视觉复核未返回 choices");
        }
        JSONObject message = choices.getJSONObject(0).getJSONObject("message");
        String content = message == null ? null : message.getStr("content");
        if (StrUtil.isBlank(content)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 视觉复核未返回内容");
        }
        return content;
    }

    private Map<Long, Double> parseScores(String content, List<PictureVO> pictures) {
        JSONArray array = parseArray(content);
        Map<Long, Double> scores = new LinkedHashMap<>();
        if (array == null) {
            return scores;
        }
        for (int i = 0; i < array.size(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (item == null) {
                continue;
            }
            Integer index = item.getInt("index");
            Double score = item.getDouble("score");
            if (index == null || score == null || index < 1 || index > pictures.size()) {
                continue;
            }
            PictureVO picture = pictures.get(index - 1);
            if (picture != null && picture.getId() != null) {
                scores.put(picture.getId(), Math.max(0D, Math.min(100D, score)));
            }
        }
        return scores;
    }

    private JSONArray parseArray(String content) {
        String value = StrUtil.blankToDefault(content, "").trim();
        int objectStart = value.indexOf('{');
        if (objectStart >= 0) {
            try {
                JSONObject object = JSONUtil.parseObj(value.substring(objectStart, value.lastIndexOf('}') + 1));
                JSONArray results = object.getJSONArray("results");
                if (results != null) {
                    return results;
                }
            } catch (Exception ignored) {
                // 继续按 JSON 数组解析。
            }
        }
        Matcher matcher = JSON_ARRAY_PATTERN.matcher(value);
        if (matcher.find()) {
            try {
                return JSONUtil.parseArray(matcher.group());
            } catch (Exception ignored) {
                return null;
            }
        }
        return null;
    }

    private String buildChatEndpoint(String baseUrl) {
        String base = StrUtil.removeSuffix(baseUrl.trim(), "/");
        return base.endsWith("/chat/completions") ? base : base + "/chat/completions";
    }
}
