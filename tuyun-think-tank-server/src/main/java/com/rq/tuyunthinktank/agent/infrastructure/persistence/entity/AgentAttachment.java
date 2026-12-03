package com.rq.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_attachment")
public class AgentAttachment {
    @TableId(type = IdType.INPUT)
    private String id;
    private Long userId;
    private String originalName;
    private String filePath;
    private String contentType;
    private Long size;
    private String status;
    private Date createTime;
}
