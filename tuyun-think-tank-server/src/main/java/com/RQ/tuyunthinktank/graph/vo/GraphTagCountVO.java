package com.RQ.tuyunthinktank.graph.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * description: 图谱关联标签或分类计数
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphTagCountVO implements Serializable {

    /**
     * 规范化键
     */
    private String key;

    /**
     * 展示名称
     */
    private String name;

    /**
     * 当前可见图片中的关联数量
     */
    private Long count;

    /**
     * 类型：TAG/CATEGORY
     */
    private String type;

    private static final long serialVersionUID = 1L;
}
