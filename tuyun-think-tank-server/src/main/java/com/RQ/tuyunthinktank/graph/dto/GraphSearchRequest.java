package com.RQ.tuyunthinktank.graph.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 按标签、分类、画幅和空间检索图片的请求
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphSearchRequest implements Serializable {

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
     * 返回数量上限
     */
    private int limit = 20;

    private static final long serialVersionUID = 1L;
}
