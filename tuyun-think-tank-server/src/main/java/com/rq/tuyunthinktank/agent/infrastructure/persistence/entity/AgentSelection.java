package com.rq.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_selection")
public class AgentSelection {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long chatId;
    private Long batchId;
    private Long itemId;
    private Long pictureId;
    private Integer pictureRevision;
    private String selectionMode;
    private String selectionSource;
    private Long selectedBy;
    private Integer isActive;
    private Date selectedAt;
}
