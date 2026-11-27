package com.RQ.tuyunthinktank.review.infrastructure.client.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class FlowableProcessStartRequest {
    private String processDefinitionKey;
    private String name;
    private String businessKey;
    private List<FlowableVariable> variables;
}
