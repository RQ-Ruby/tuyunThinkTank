package com.RQ.tuyunthinktank.review.api.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class PictureReviewEngineEventVO implements Serializable {
    private String id;
    private String nodeKey;
    private String nodeName;
    private String nodeType;
    private String status;
    private String assignee;
    private Date startedAt;
    private Date endedAt;
    private static final long serialVersionUID = 1L;
}
