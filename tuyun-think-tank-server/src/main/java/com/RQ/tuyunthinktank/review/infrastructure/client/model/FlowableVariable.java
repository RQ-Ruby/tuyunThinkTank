package com.RQ.tuyunthinktank.review.infrastructure.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlowableVariable {
    private String name;
    private String type;
    private Object value;
    private String scope;

    public FlowableVariable(String name, String type, Object value) {
        this.name = name;
        this.type = type;
        this.value = value;
    }
}
