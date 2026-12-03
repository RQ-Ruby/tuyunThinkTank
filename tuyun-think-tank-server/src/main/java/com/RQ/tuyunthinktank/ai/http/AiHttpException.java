package com.RQ.tuyunthinktank.ai.http;

/** AI 出站请求失败，状态码为 0 表示连接、序列化或读取阶段异常。 */
public class AiHttpException extends RuntimeException {
    private final int statusCode;

    public AiHttpException(int statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public AiHttpException(String message, Throwable cause) {
        super(message, cause);
        this.statusCode = 0;
    }

    public int getStatusCode() {
        return statusCode;
    }
}