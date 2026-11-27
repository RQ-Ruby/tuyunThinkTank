package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_turn_event")
public class AgentTurnEvent {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long turnId;
    private Integer seqNo;
    private String eventType;
    private String payloadJson;
    private Date createTime;
}
