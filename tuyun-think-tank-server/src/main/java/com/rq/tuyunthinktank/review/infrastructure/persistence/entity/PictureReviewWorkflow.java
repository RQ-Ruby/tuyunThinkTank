package com.rq.tuyunthinktank.review.infrastructure.persistence.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 图片审批流程的业务投影。
 *
 * <p>Flowable 的 ACT_* 表是流程事实来源，本表用于列表、待办和快速查询。
 * 投影同步失败时可通过 Flowable 历史重新恢复。</p>
 */
@Data
@TableName("picture_review_workflow")
public class PictureReviewWorkflow implements Serializable {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long pictureId;

    private String processInstanceId;

    private String processDefinitionKey;

    private Long currentSubmissionId;

    private Long submitterId;

    private String status;

    private String syncStatus;

    private String currentTaskId;

    private String currentTaskKey;

    private String currentTaskName;

    private Date currentTaskStartedAt;

    private Integer roundNo;

    private Integer resubmitCount;

    private Integer maxResubmitCount;

    /**
     * 活动流程固定为 1；流程结束后置为 NULL，使同一图片可以开启下一笔流程。
     */
    private Integer activeKey;

    private String lastError;

    private Date startedAt;

    private Date endedAt;

    private Date createTime;

    private Date updateTime;

    private static final long serialVersionUID = 1L;
}
