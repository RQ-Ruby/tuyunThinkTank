package com.RQ.tuyunthinktank.ai.chat;

/** Chat Completions 响应结构异常，按原因保留各业务方的错误文案。 */
public class ChatCompletionException extends RuntimeException {
    public enum Reason {
        NO_CHOICES,
        INVALID_RESPONSE
    }

    private final Reason reason;

    public ChatCompletionException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public ChatCompletionException(Reason reason, String message, Throwable cause) {
        super(message, cause);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}