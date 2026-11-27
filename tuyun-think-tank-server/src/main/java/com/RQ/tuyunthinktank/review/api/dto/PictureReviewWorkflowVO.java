package com.RQ.tuyunthinktank.review.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Data
public class PictureReviewWorkflowVO implements Serializable {
    private Long pictureId;
    private String pictureName;
    private String pictureUrl;
    private String thumbnailUrl;
    private Long workflowId;
    private String processInstanceId;
    private String status;
    private String statusText;
    private String syncStatus;
    private String syncError;
    private String currentTaskId;
    private String currentNodeKey;
    private String currentNodeName;
    private Long currentSubmissionId;
    private Integer roundNo;
    private Integer resubmitCount;
    private Integer maxResubmitCount;
    private Date startedAt;
    private Date endedAt;
    private boolean engineAvailable;
    private List<String> availableActions = new ArrayList<>();
    private List<PictureReviewTimelineEventVO> events = new ArrayList<>();
    private List<PictureReviewEngineEventVO> engineEvents = new ArrayList<>();
    private static final long serialVersionUID = 1L;
}
