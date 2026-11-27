package com.RQ.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

/** Agent 工具管理视图。 */
@Data
@Builder
public class AgentToolConfigVO {
    private String toolName;
    private String displayName;
    private String category;
    private String description;
    private Boolean enabled;
    private Boolean readOnly;
    private Boolean requiresConfirmation;
    private Integer sortOrder;
}