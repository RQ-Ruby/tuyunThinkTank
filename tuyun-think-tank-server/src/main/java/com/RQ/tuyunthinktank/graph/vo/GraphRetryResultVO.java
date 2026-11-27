package com.RQ.tuyunthinktank.graph.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 管理员批量重试图谱同步结果
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphRetryResultVO implements Serializable {

    /**
     * 请求重试数量
     */
    private int requested;

    /**
     * 成功数量
     */
    private int successCount;

    /**
     * 失败数量
     */
    private int failedCount;

    /**
     * 失败图片 ID
     */
    private List<Long> failedPictureIds;

    /**
     * 失败原因，不含连接密码
     */
    private List<String> errors;

    /**
     * 执行说明
     */
    private String message;

    private static final long serialVersionUID = 1L;
}
