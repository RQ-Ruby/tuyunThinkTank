package com.rq.tuyunthinktank.graph.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 管理员重试图谱同步请求
 *
 */
@Data
public class GraphRetryRequest implements Serializable {

    /**
     * 指定需要重试的图片 ID
     */
    private List<Long> pictureIds;

    /**
     * 是否重试所有失败任务
     */
    private Boolean retryFailed;

    /**
     * 重试失败任务时的最大数量
     */
    private int limit = 50;

    private static final long serialVersionUID = 1L;
}
