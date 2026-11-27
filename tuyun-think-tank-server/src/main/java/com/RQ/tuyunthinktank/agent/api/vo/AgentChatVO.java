package com.RQ.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

/** Agent 会话视图。 */
@Data
@Builder
public class AgentChatVO {
    private Long id;
    private String title;
    private Long contextSpaceId;
    private Integer lastTurnNo;
    private Date lastMessageAt;
    private Date createTime;
}