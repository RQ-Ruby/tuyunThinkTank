package com.RQ.tuyunthinktank.graph.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 标签和分类连续探索结果
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphExploreVO implements Serializable {

    /**
     * 当前页图片
     */
    private List<GraphPictureMatchVO> records;

    /**
     * 当前页号
     */
    private long current;

    /**
     * 每页数量
     */
    private long pageSize;

    /**
     * 当前账号可见的匹配总数
     */
    private long total;

    /**
     * 可见结果中的关联标签计数
     */
    private List<GraphTagCountVO> relatedTags;

    /**
     * 可见结果中的关联分类计数
     */
    private List<GraphTagCountVO> relatedCategories;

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
