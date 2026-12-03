package com.rq.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

/** Agent 临时附件视图。 */
@Data
@Builder
public class AgentAttachmentVO {
    private String id;
    private String originalName;
    private String contentType;
    private Long size;
    private String previewUrl;
}