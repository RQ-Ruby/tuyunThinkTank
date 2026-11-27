package com.RQ.tuyunthinktank.model.enums;

import lombok.Getter;

/**
 * description: 图片入库提交记录状态
 *
 * @author richdu
 * @date 2026/11/27 15:30
 */
@Getter
public enum PictureSubmissionStatusEnum {

    PENDING("待审核", 0),
    PASS("通过", 1),
    REJECT("拒绝", 2),
    SUPERSEDED("已被新提交替代", 3),
    RETURN("退回修改", 4);

    private final String text;
    private final int value;

    PictureSubmissionStatusEnum(String text, int value) {
        this.text = text;
        this.value = value;
    }
}
