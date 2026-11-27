package com.RQ.tuyunthinktank.vector;

import com.RQ.tuyunthinktank.model.vo.PictureVO;
import lombok.Data;

import java.io.Serializable;

/**
 * 搜索结果。图片字段使用独立 VO，避免污染图片主对象。
 */
@Data
public class PictureMatchVO implements Serializable {

    /**
     * 已通过发布状态和权限校验的图片。
     */
    private PictureVO picture;

    /**
     * 匹配分数。关键词为规则分，语义检索为余弦相似度。
     */
    private Double score;

    /**
     * 中文匹配理由。
     */
    private String matchReason;

    private static final long serialVersionUID = 1L;
}