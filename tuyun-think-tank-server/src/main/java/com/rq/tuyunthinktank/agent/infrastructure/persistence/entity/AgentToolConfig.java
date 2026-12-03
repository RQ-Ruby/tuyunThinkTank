package com.rq.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_tool_config")
public class AgentToolConfig {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String toolName;
    private String displayName;
    private String category;
    private String description;
    private Integer enabled;
    private Integer readOnly;
    private Integer requiresConfirmation;
    private Integer timeoutMs;
    private Integer maxResultSize;
    private Integer sortOrder;
    private Long updatedBy;
    private Integer version;
    private Date createTime;
    private Date updateTime;
}
