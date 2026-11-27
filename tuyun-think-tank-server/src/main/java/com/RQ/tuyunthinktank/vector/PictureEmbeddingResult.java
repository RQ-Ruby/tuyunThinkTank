package com.RQ.tuyunthinktank.vector;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 图片描述向量化结果。
 *
 * <p>这里的向量是“视觉模型生成的中文画面描述 + 图片元数据”的文本向量，
 * 不是像素级多模态向量。</p>
 */
@Data
public class PictureEmbeddingResult {

    /**
     * 1536 维浮点向量。
     */
    private List<Double> embedding = new ArrayList<>();

    /**
     * 图片来源和元数据的内容哈希。
     */
    private String sourceHash;

    /**
     * 生成向量的模型版本。
     */
    private String modelVersion;

    /**
     * 视觉模型生成的画面描述。
     */
    private String description;

    /**
     * 图片修订号。
     */
    private Integer revision;
}