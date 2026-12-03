package com.RQ.tuyunthinktank.model.vo;

import lombok.Data;

/**
 * 空间等级
 */
@Data
public class SpaceLevelVO {

    private int value;

    private String text;

    private long maxCount;

    private long maxSize;

    public SpaceLevelVO(int value, String text, long maxCount, long maxSize) {
        this.value = value;
        this.text = text;
        this.maxCount = maxCount;
        this.maxSize = maxSize;
    }
}
