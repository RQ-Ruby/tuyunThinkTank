package com.RQ.tuyunthinktank.agent.domain.tool;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CandidatePicture {
    private Long pictureId;
    private Integer revision;
    private Double score;
    private String reason;
    private Object picture;
}
