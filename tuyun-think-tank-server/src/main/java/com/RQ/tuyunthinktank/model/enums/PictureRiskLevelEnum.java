package com.RQ.tuyunthinktank.model.enums;

import lombok.Getter;

/**
 * description: 图片内容风险级别
 *
 * @author richdu
 * @date 2026/11/27 16:10
 */
@Getter
public enum PictureRiskLevelEnum {

    LOW("低风险", "LOW"),
    MEDIUM("疑似风险", "MEDIUM"),
    HIGH("高风险", "HIGH"),
    UNKNOWN("未知", "UNKNOWN");

    private final String text;
    private final String value;

    PictureRiskLevelEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    public static PictureRiskLevelEnum fromValue(String value) {
        if (value == null) {
            return UNKNOWN;
        }
        String normalized = value.trim().toUpperCase();
        for (PictureRiskLevelEnum item : values()) {
            if (item.value.equals(normalized)) {
                return item;
            }
        }
        return UNKNOWN;
    }
}
