package com.rq.tuyunthinktank.graph.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * description: 图谱关联标签或分类计数
 *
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
