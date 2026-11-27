package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_turn")
public class AgentTurn {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long chatId;
    private Integer turnNo;
    private String clientRequestId;
    private String status;
    private Integer stepCount;
    private Integer modelCallCount;
    private String model;
    private Integer promptTokens;
    private Integer completionTokens;
    private String errorCode;
    private String errorMessage;
    private Date startedAt;
    private Date finishedAt;
    private Date createTime;
    private Date updateTime;
}
