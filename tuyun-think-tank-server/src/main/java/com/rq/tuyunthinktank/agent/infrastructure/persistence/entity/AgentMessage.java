package com.rq.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_message")
public class AgentMessage {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long chatId;
    private Long turnId;
    private Integer sequenceNo;
    private String messageRole;
    private String messageType;
    private String content;
    private String contentJson;
    private String status;
    private String clientRequestId;
    private Date createTime;
}
