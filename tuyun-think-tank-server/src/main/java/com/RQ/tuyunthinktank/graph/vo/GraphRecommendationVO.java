package com.RQ.tuyunthinktank.graph.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 主题相关图片推荐结果
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphRecommendationVO implements Serializable {

    /**
     * 推荐图片列表
     */
    private List<GraphPictureMatchVO> records;

    /**
     * 空结果或执行说明
     */
    private String message;

    private static final long serialVersionUID = 1L;
}
