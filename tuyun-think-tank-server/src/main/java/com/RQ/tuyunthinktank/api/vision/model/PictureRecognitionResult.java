package com.RQ.tuyunthinktank.api.vision.model;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * description: AI 图片识别结果
 *
 * @author richdu
 * @date 2026/11/27 16:20
 */
@Data
public class PictureRecognitionResult implements Serializable {

    /**
     * 图片简介
     */
    private String description;

    /**
     * 候选标签
     */
    private List<String> tags = new ArrayList<>();

    /**
     * 建议分类
     */
    private String category;

    private static final long serialVersionUID = 1L;
}
