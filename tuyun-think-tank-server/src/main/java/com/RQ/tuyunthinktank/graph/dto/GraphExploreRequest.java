package com.RQ.tuyunthinktank.graph.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 标签和分类连续探索请求
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphExploreRequest implements Serializable {

    /**
     * 必须同时匹配的标签名称
     */
    private List<String> tags;

    /**
     * 分类名称
     */
    private String category;

    /**
     * 画幅方向：horizontal/vertical/square
     */
    private String orientation;

    /**
     * 空间 ID，可为空
     */
    private Long spaceId;

    /**
     * 当前页号，从 1 开始
     */
    private int current = 1;

    /**
     * 每页数量
     */
    private int pageSize = 12;

    private static final long serialVersionUID = 1L;
}
