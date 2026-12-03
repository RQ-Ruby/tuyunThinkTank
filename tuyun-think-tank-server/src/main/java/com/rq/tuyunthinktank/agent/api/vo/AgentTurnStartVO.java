package com.rq.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

/** 一轮 Agent 对话启动回执。 */
@Data
@Builder
public class AgentTurnStartVO {
    private Long chatId;
    private Long turnId;
    private Integer turnNo;
    private String status;
}