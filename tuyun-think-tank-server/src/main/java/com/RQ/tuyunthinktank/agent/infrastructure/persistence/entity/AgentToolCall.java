package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_tool_call")
public class AgentToolCall {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long chatId;
    private Long turnId;
    private Integer stepNo;
    private String callId;
    private String toolName;
    private String argumentJson;
    private String argumentDigest;
    private String dedupeKey;
    private String idempotencyKey;
    private String resultJson;
    private String status;
    private String displayName;
    private String summary;
    private Integer requiresConfirmation;
    private String confirmationToken;
    private String confirmationStatus;
    private Long confirmedBy;
    private Date confirmedAt;
    private Long businessResultId;
    private Integer retryCount;
    private String errorCode;
    private String errorMessage;
    private Date startedAt;
    private Date finishedAt;
    private Date createTime;
    private Date updateTime;
}
