package com.rq.tuyunthinktank.ai.http;

import cn.hutool.http.ContentType;
import cn.hutool.http.Header;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import org.springframework.stereotype.Component;

import java.util.Map;

/** 统一 AI 出站 HTTP 的鉴权、超时、状态码和连接关闭。 */
@Component
public class AiHttpClient {

    public String postJson(String endpoint, String apiKey, String requestBody, int timeoutMs) {
        return postJson(endpoint, apiKey, requestBody, timeoutMs, Map.of());
    }

    public String postJson(String endpoint, String apiKey, String requestBody,
                           int timeoutMs, Map<String, String> headers) {
        HttpRequest request = HttpRequest.post(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + apiKey)
                .header(Header.CONTENT_TYPE, ContentType.JSON.getValue())
                .body(requestBody);
        applyTimeout(request, timeoutMs);
        headers.forEach(request::header);
        return execute(request);
    }

    public String getJson(String endpoint, String apiKey, int timeoutMs) {
        HttpRequest request = HttpRequest.get(endpoint)
                .header(Header.AUTHORIZATION, "Bearer " + apiKey);
        applyTimeout(request, timeoutMs);
        return execute(request);
    }

    public byte[] getBytes(String url, int timeoutMs) {
        HttpRequest request = HttpRequest.get(url);
        applyTimeout(request, timeoutMs);
        try (HttpResponse response = request.execute()) {
            ensureSuccess(response);
            return response.bodyBytes();
        } catch (AiHttpException e) {
            throw e;
        } catch (Exception e) {
            throw new AiHttpException("AI 资源下载失败", e);
        }
    }

    private String execute(HttpRequest request) {
        try (HttpResponse response = request.execute()) {
            ensureSuccess(response);
            return response.body();
        } catch (AiHttpException e) {
            throw e;
        } catch (Exception e) {
            throw new AiHttpException("AI 请求失败", e);
        }
    }

    private void ensureSuccess(HttpResponse response) {
        if (!response.isOk()) {
            throw new AiHttpException(response.getStatus(), "AI 服务返回 HTTP " + response.getStatus());
        }
    }

    private void applyTimeout(HttpRequest request, int timeoutMs) {
        if (timeoutMs > 0) {
            request.timeout(timeoutMs);
        }
    }
}