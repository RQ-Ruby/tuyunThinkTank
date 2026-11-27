package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_followup")
public class AgentFollowup {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long chatId;
    private Long turnId;
    private Integer turnNo;
    private String itemsJson;
    private Date createTime;
    private Date updateTime;
}
