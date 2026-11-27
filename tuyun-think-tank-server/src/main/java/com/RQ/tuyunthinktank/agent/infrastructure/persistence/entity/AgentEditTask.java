package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("agent_edit_task")
public class AgentEditTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;
    private Long sourcePictureId;
    private Integer sourceRevision;
    private String operation;
    private String paramsJson;
    private String externalTaskId;
    private String previewUrl;
    private String status;
    private String errorMessage;
    private Date createTime;
    private Date updateTime;
}
