package com.RQ.tuyunthinktank.review.infrastructure.client;

/**
 * Flowable REST 调用失败。消息可直接展示给用户，不包含认证信息。
 */
public class FlowableRestException extends RuntimeException {

    public FlowableRestException(String message) {
        super(message);
    }

    public FlowableRestException(String message, Throwable cause) {
        super(message, cause);
    }
}
