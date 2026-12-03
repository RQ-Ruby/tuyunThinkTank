package com.rq.tuyunthinktank.agent.domain.tool;

import lombok.Builder;
import lombok.Data;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class ToolDescriptor {
    private String name;
    private String displayName;
    private String category;
    private String description;
    private Map<String, Object> inputSchema;
    private boolean readOnly;
    private boolean requiresConfirmation;
    private boolean internal;
    private int timeoutMs;
    /** 单轮调用上限；0 表示不限制。 */
    private int maxCallsPerTurn;
    private List<String> allowedRoles;
    private int sortOrder;

    public List<String> roles() {
        return allowedRoles == null ? Collections.emptyList() : allowedRoles;
    }
}
