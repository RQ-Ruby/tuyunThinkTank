package com.RQ.tuyunthinktank.model.enums;

import lombok.Getter;

/**
 * description: 图片内容安全检测状态
 *
 * @author richdu
 * @date 2026/11/27 16:10
 */
@Getter
public enum PictureDetectionStatusEnum {

    NOT_CHECKED("未检测", 0),
    SUCCESS("检测成功", 1),
    FAILED("检测失败", 2);

    private final String text;
    private final int value;

    PictureDetectionStatusEnum(String text, int value) {
        this.text = text;
        this.value = value;
    }
}
