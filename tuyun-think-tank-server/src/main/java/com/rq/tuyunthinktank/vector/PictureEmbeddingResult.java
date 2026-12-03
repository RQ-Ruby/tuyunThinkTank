package com.rq.tuyunthinktank.vector;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 图片像素多模态向量化结果。
 *
 * <p>这里的向量由 qwen3-vl-embedding 直接编码图片像素和文字查询，
 * 图片与中文查询共享同一个多模态向量空间。</p>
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
     * 兼容字段：旧版本保存的画面描述，像素级模型不再依赖该字段。
     */
    private String description;

    /**
     * 图片修订号。
     */
    private Integer revision;
}