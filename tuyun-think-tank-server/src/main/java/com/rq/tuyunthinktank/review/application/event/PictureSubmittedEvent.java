package com.rq.tuyunthinktank.review.application.event;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Date;

/**
 * 图片提交记录保存成功、业务事务提交后发布。
 */
@Data
@AllArgsConstructor
public class PictureSubmittedEvent {
    private Long pictureId;
    private Long submissionId;
    private Integer submissionVersion;
    private Long submitterId;
    private String riskLevel;
    private boolean autoReviewed;
    private Date submittedAt;
}
