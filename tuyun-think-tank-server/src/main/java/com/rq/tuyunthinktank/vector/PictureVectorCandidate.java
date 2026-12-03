package com.rq.tuyunthinktank.vector;

import lombok.Data;

/**
 * pgvector 返回的候选图片。
 */
@Data
public class PictureVectorCandidate {

    /**
     * 图片 ID。
     */
    private Long pictureId;

    /**
     * 余弦相似度，越高越相似。
     */
    private Double score;

    /**
     * 中文匹配理由。
     */
    private String matchReason;

    public PictureVectorCandidate() {
    }

    public PictureVectorCandidate(Long pictureId, Double score, String matchReason) {
        this.pictureId = pictureId;
        this.score = score;
        this.matchReason = matchReason;
    }
}