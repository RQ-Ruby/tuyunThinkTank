package com.rq.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_chat")
public class AgentChat {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private String title;
    private Long contextSpaceId;
    private Integer status;
    private Integer lastTurnNo;
    private Date lastMessageAt;
    private Date createTime;
    private Date updateTime;
    @TableLogic
    private Integer isDelete;
}
