package com.rq.tuyunthinktank.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 图片外部索引同步任务。
 */
@Data
@TableName("picture_index_sync")
public class PictureIndexSync implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    @TableField("picture_id")
    private Long pictureId;

    @TableField("target_type")
    private String targetType;

    @TableField("desired_revision")
    private Integer desiredRevision;

    @TableField("processed_revision")
    private Integer processedRevision;

    private String status;

    @TableField("error_message")
    private String errorMessage;

    @TableField("update_time")
    private Date updateTime;

    @TableField("create_time")
    private Date createTime;

    private static final long serialVersionUID = 1L;
}
