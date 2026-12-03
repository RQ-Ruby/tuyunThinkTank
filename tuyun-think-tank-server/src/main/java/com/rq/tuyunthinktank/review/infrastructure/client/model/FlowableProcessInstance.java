package com.rq.tuyunthinktank.review.infrastructure.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlowableProcessInstance {
    private String id;
    private String businessKey;
    private String processDefinitionId;
    private String activityId;
    private boolean ended;
    private Date startTime;
    private String startUserId;
    private List<FlowableVariable> variables;
}
