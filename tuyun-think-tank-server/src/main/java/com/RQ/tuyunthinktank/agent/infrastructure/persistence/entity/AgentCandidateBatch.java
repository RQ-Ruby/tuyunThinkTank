package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_candidate_batch")
public class AgentCandidateBatch {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long chatId;
    private Long turnId;
    private String toolCallId;
    private Integer batchNo;
    private String sourceTool;
    private String queryDigest;
    private String scopeJson;
    private String title;
    private Date createTime;
}
