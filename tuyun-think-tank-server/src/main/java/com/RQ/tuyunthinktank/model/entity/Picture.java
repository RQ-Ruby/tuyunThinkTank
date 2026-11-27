package com.RQ.tuyunthinktank.model.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.util.Date;

/**
 * 图片
 *
 * @TableName picture
 */
@TableName(value = "picture")
@Data
public class Picture {
    /**
     * id
     */
    //IdType.ASSIGN_ID 生成更长的id，防止别人爬虫
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 图片 url
     */
    private String url;

    /**
     * 缩略图 url
     */
    private String thumbnailUrl;

    /**
     * 空间类型
     */
    private String spaceType;

    /**
     * 图片名称
     */
    private String name;

    /**
     * 简介
     */
    private String introduction;

    /**
     * 分类
     */
    private String category;

    /**
     * 空间id
     */
    private Long spaceId;

    /**
     * 标签（JSON 数组）
     */
    private String tags;

    /**
     * 图片体积
     */
    private Long picSize;

    /**
     * 图片宽度
     */
    private Integer picWidth;

    /**
     * 图片高度
     */
    private Integer picHeight;

    /**
     * 图片宽高比例
     */
    private Double picScale;

    /**
     * 图片格式
     */
    private String picFormat;

    /**
     * 创建用户 id
     */
    private Long userId;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 编辑时间
     */
    private Date editTime;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 是否删除
     */
    //逻辑删除注解
    @TableLogic
    private Integer isDelete;

    /**
     * 是否为草稿：0-已发布; 1-草稿
     */
    private Integer isDraft;

    /**
     * 状态：0-待审核; 1-通过; 2-拒绝
     */
    private Integer reviewStatus;

    /**
     * 审核信息
     */
    private String reviewMessage;

    /**
     * 审核人 id
     */
    private Long reviewerId;

    /**
     * 审核时间
     */
    private Date reviewTime;

    /**
     * 图片内容修订号，每次编辑或替换文件后递增
     */
    private Integer revision;

    /**
     * 最近一次内容风险级别：LOW/MEDIUM/HIGH/UNKNOWN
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


    //    序列化版本号，防止反序列化时出现错误
    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
