package com.RQ.tuyunthinktank.review.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
public class PictureReviewTodoPageVO implements Serializable {
    private long total;
    private long current;
    private long pageSize;
    private PictureReviewSummaryVO summary = new PictureReviewSummaryVO();
    private List<PictureReviewTodoVO> records = new ArrayList<>();
    private static final long serialVersionUID = 1L;
}
