package com.RQ.tuyunthinktank.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * description: 图片每次提交入库审核的版本记录
 *
 * @author richdu
 * @date 2026/11/27 15:30
 */
@Data
@TableName("picture_submission")
public class PictureSubmission implements Serializable {

    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 图片 id
     */
    private Long pictureId;

    /**
     * 提交幂等键
     */
    private String requestId;

    /**
     * 提交轮次
     */
    private Integer version;

    /**
     * 提交时的图片修订号
     */
    private Integer pictureRevision;

    /**
     * 提交状态
     */
    private Integer status;

    /**
     * 提交时图片名称快照
     */
    private String snapshotName;

    /**
     * 提交时图片地址快照
     */
    private String snapshotUrl;

    /**
     * 提交时图片简介快照
     */
    private String snapshotIntroduction;

    /**
     * 提交时图片分类快照
     */
    private String snapshotCategory;

    /**
     * 提交时图片标签快照
     */
    private String snapshotTags;

    /**
     * 提交人 id
     */
    private Long submittedBy;

    /**
     * 提交时间
     */
    private Date submittedAt;

    /**
     * 审核人 id
     */
    private Long reviewerId;

    /**
     * 审核时间
     */
    private Date reviewedAt;

    /**
     * 审核意见
     */
    private String reviewMessage;

    /**
     * 内容风险级别：LOW/MEDIUM/HIGH/UNKNOWN
     */
    private String riskLevel;

    /**
     * 内容安全检测状态：0-未检测; 1-检测成功; 2-检测失败
     */
    private Integer detectionStatus;

    /**
     * 内容安全检测原因
     */
    private String detectionReason;

    /**
     * 内容安全检测时间
     */
    private Date detectionAt;

    /**
     * 是否由 AI 自动初审通过：0-否; 1-是
     */
    private Integer autoReviewed;

    private static final long serialVersionUID = 1L;
}
