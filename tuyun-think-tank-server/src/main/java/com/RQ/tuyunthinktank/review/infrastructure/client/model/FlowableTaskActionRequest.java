package com.RQ.tuyunthinktank.review.infrastructure.client.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class FlowableTaskActionRequest {
    private String action;
    private List<FlowableVariable> variables;
}
