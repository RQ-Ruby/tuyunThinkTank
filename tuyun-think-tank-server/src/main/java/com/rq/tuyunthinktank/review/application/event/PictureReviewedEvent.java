package com.rq.tuyunthinktank.review.application.event;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.Date;

/**
 * 人工审核业务状态更新成功后发布。
 */
@Data
@AllArgsConstructor
public class PictureReviewedEvent {
    private Long pictureId;
    private Long submissionId;
    private Integer submissionVersion;
    private Long reviewerId;
    private Integer reviewStatus;
    private String reviewMessage;
    private String taskId;
    private Date reviewedAt;
}
