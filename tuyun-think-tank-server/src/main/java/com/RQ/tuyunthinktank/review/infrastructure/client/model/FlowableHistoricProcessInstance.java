package com.RQ.tuyunthinktank.review.infrastructure.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Date;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlowableHistoricProcessInstance {
    private String id;
    private String businessKey;
    private String processDefinitionId;
    private Date startTime;
    private Date endTime;
    private Long durationInMillis;
    private String deleteReason;
    private String startUserId;
}
