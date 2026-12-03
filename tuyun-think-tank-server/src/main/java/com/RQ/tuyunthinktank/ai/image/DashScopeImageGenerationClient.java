package com.RQ.tuyunthinktank.ai.image;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.ai.http.AiHttpClient;
import com.RQ.tuyunthinktank.ai.http.AiHttpException;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 阿里云百炼图像生成出站客户端。 */
@Component
public class DashScopeImageGenerationClient implements ImageGenerationClient {

    private final AiHttpClient httpClient;
    private final ObjectMapper objectMapper;

    public DashScopeImageGenerationClient(AiHttpClient httpClient, ObjectMapper objectMapper) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public byte[] generate(ImageGenerationRequest request) throws Exception {
        List<Map<String, Object>> content = new ArrayList<>();
        if (StrUtil.isNotBlank(request.referenceImage())) {
            Map<String, Object> image = new LinkedHashMap<>();
            image.put("image", request.referenceImage());
            content.add(image);
        }
        Map<String, Object> text = new LinkedHashMap<>();
        text.put("text", request.prompt().trim());
        content.add(text);

        Map<String, Object> userMessage = new LinkedHashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", content);
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("messages", List.of(userMessage));
        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("prompt_extend", true);
        parameters.put("watermark", false);
        if (StrUtil.isNotBlank(request.size())) {
            parameters.put("size", request.size().replace("x", "*"));
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", request.model());
        body.put("input", input);
        body.put("parameters", parameters);

        int timeout = request.timeoutMs() <= 0 ? 120000 : request.timeoutMs();
        String responseBody = httpClient.postJson(
                generationEndpoint(request.baseUrl()), request.apiKey(),
                objectMapper.writeValueAsString(body), timeout);
        return readGeneratedImage(responseBody);
    }

    private String generationEndpoint(String baseUrl) {
        String base = StrUtil.blankToDefault(baseUrl, "https://dashscope.aliyuncs.com/api/v1").trim();
        return StrUtil.removeSuffix(base, "/") + "/services/aigc/multimodal-generation/generation";
    }

    private byte[] readGeneratedImage(String responseBody) {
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
        try {
            return httpClient.getBytes(imageUrl, 120000);
        } catch (AiHttpException e) {
            if (e.getStatusCode() > 0) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "生成图片下载失败（HTTP " + e.getStatusCode() + "）");
            }
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "图片生成失败，请稍后重试");
        }
    }
}