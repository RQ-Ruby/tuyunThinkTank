package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.util.Date;

@Data
@TableName("agent_candidate_item")
public class AgentCandidateItem {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long batchId;
    private Integer sequenceNo;
    private Long pictureId;
    private Integer pictureRevision;
    private BigDecimal score;
    private String matchReason;
    private String snapshotJson;
    private Date createTime;
}
