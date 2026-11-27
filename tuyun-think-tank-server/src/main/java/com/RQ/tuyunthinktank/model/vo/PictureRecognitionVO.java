package com.RQ.tuyunthinktank.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 图片 AI 识别视图
 *
 * @author richdu
 * @date 2026/11/27 16:20
 */
@Data
public class PictureRecognitionVO implements Serializable {

    /**
     * 图片简介
     */
    private String description;

    /**
     * 候选标签
     */
    private List<String> tags;

    /**
     * 建议分类
     */
    private String category;

    private static final long serialVersionUID = 1L;
}
