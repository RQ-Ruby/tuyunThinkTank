package com.RQ.tuyunthinktank.review.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class PictureReviewTimelineEventVO implements Serializable {
    private String eventId;
    private String kind;
    private String title;
    private String description;
    private String status;
    private Integer submissionVersion;
    private String actorName;
    private String decision;
    private Date occurredAt;
    private Date finishedAt;
    private static final long serialVersionUID = 1L;
}
