package com.RQ.tuyunthinktank.review.api.dto;

import lombok.Data;

import java.io.Serializable;

@Data
public class PictureReviewSummaryVO implements Serializable {
    private long pendingReview;
    private long waitingResubmit;
    private long completedToday;
    private long syncFailed;
    private static final long serialVersionUID = 1L;
}
