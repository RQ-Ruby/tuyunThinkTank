package com.rq.tuyunthinktank.agent.domain.react;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AgentSelectionView {
    private Long batchId;
    private Long itemId;
    private Long pictureId;
    private Integer pictureRevision;
    private Integer sequenceNo;
    private String name;
}
