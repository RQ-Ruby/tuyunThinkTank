package com.rq.tuyunthinktank.review.infrastructure.client.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class FlowableDataResponse<T> {
    private List<T> data = new ArrayList<>();
    private Long total;
    private Integer start;
    private Integer size;
    private String sort;
    private String order;
}
