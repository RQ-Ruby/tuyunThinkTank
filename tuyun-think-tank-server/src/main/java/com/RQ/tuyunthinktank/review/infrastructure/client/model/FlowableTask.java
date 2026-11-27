package com.RQ.tuyunthinktank.review.infrastructure.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.Date;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlowableTask {
    private String id;
    private String name;
    private String description;
    private String taskDefinitionKey;
    private String assignee;
    private String owner;
    private String processInstanceId;
    private String processDefinitionId;
    private Date createTime;
    private Date claimTime;
    private List<FlowableVariable> variables;
}
