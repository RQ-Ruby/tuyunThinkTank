package com.RQ.tuyunthinktank.graph;

/**
 * description: 图谱外部调用异常
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
public class PictureGraphException extends RuntimeException {

    /**
     * 使用错误信息创建异常
     *
     * @param message 错误信息
     */
    public PictureGraphException(String message) {
        super(message);
    }

    /**
     * 使用错误信息和原始异常创建异常
     *
     * @param message 错误信息
     * @param cause   原始异常
     */
    public PictureGraphException(String message, Throwable cause) {
        super(message, cause);
    }
}
