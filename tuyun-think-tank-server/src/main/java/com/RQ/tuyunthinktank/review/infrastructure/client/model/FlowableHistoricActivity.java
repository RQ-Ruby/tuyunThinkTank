package com.RQ.tuyunthinktank.review.infrastructure.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Date;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlowableHistoricActivity {
    private String id;
    private String activityId;
    private String activityName;
    private String activityType;
    private String taskId;
    private String assignee;
    private String processInstanceId;
    private Date startTime;
    private Date endTime;
    private Long durationInMillis;
}
