package com.RQ.tuyunthinktank.agent.api.dto;

import lombok.Data;

/** 用户点击候选图片卡片后的选择请求。 */
@Data
public class AgentSelectionRequest {
    private Long chatId;
    private Long batchId;
    private Long itemId;
    private Boolean selected;
}