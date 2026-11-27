package com.RQ.tuyunthinktank.agent.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.util.Date;

@Data
@TableName("picture_import_record")
public class PictureImportRecord {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long operatorId;
    private String requestId;
    private Long sourcePictureId;
    private Integer sourceRevision;
    private Long sourceSpaceId;
    private Long targetSpaceId;
    private Long targetPictureId;
    private Long submissionId;
    private String status;
    private String errorMessage;
    private Date createTime;
    private Date updateTime;
}
