package com.rq.tuyunthinktank.agent.api.dto;

import lombok.Data;

import java.util.List;

/** 发起一轮 Agent 对话的请求。 */
@Data
public class AgentTurnRequest {
    private String message;
    private String clientRequestId;
    private Long contextSpaceId;
    /** 图片详情页带入的当前图片编号，只传编号，不传图片对象。 */
    private Long pictureId;
    private List<String> attachmentIds;
    /** 用户选择的图像创作模式；为空表示自动检索或普通对话。 */
    private String generationMode;
}
