package com.rq.tuyunthinktank.agent.api.vo;

import lombok.Builder;
import lombok.Data;

import java.util.Date;

/** Agent 历史消息视图。 */
@Data
@Builder
public class AgentMessageVO {
    private Long id;
    private Long turnId;
    private String messageRole;
    private String messageType;
    private String content;
    private String contentJson;
    private Date createTime;
}