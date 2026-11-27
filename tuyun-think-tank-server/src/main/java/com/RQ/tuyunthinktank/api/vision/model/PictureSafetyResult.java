package com.RQ.tuyunthinktank.api.vision.model;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * description: AI 图片内容安全检测结果
 *
 * @author richdu
 * @date 2026/11/27 16:20
 */
@Data
public class PictureSafetyResult implements Serializable {

    /**
     * 风险级别：LOW/MEDIUM/HIGH/UNKNOWN
     */
    private String riskLevel;

    /**
     * 风险原因
     */
    private String riskReason;

    /**
     * 是否可直接自动通过
     */
    private boolean safe;

    /**
     * 命中的风险类别
     */
    private List<String> categories = new ArrayList<>();

    private static final long serialVersionUID = 1L;
}
