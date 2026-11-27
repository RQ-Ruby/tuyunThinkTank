package com.RQ.tuyunthinktank.review.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class PictureReviewTodoVO implements Serializable {
    private Long workflowId;
    private Long pictureId;
    private String pictureName;
    private String thumbnailUrl;
    private Long submissionId;
    private Integer submissionVersion;
    private String submitterName;
    private Date submittedAt;
    private String riskLevel;
    private String detectionReason;
    private String currentNodeKey;
    private String currentNodeName;
    private String currentTaskId;
    private Integer resubmitCount;
    private Integer maxResubmitCount;
    private String syncStatus;
    private long waitingMinutes;
    private static final long serialVersionUID = 1L;
}
