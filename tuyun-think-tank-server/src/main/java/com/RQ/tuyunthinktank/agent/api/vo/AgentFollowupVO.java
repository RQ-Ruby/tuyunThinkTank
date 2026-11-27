package com.RQ.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

import java.util.List;

/** 当前会话的可点击追问。 */
@Data
@Builder
public class AgentFollowupVO {
    private Long turnId;
    private Integer turnNo;
    private List<String> items;
}