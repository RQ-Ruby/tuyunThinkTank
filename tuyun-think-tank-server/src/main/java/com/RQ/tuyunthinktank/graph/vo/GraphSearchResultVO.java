package com.RQ.tuyunthinktank.graph.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 图属性检索结果
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphSearchResultVO implements Serializable {

    /**
     * 已通过权限过滤的匹配图片
     */
    private List<GraphPictureMatchVO> records;

    /**
     * 可见匹配总数
     */
    private long total;

    /**
     * 结果说明
     */
    private String message;

    /**
     * 是否因扫描上限而可能截断
     */
    private boolean truncated;

    private static final long serialVersionUID = 1L;
}
