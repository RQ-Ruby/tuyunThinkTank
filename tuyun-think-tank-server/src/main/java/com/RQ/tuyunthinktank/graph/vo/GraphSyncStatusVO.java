package com.RQ.tuyunthinktank.graph.vo;

import com.RQ.tuyunthinktank.model.vo.PictureVO;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * description: 管理员查看的单图片图谱同步状态
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphSyncStatusVO implements Serializable {

    /**
     * 图片 ID
     */
    private Long pictureId;

    /**
     * 图片名称
     */
    private String pictureName;

    /**
     * 空间 ID
     */
    private Long spaceId;

    /**
     * 管理员展示用图片信息
     */
    private PictureVO picture;

    /**
     * 期望同步的修订号
     */
    private Integer desiredRevision;

    /**
     * 已同步的修订号
     */
    private Integer processedRevision;

    /**
     * 同步状态
     */
    private String status;

    /**
     * 中文同步状态
     */
    private String statusText;

    /**
     * 失败原因
     */
    private String errorMessage;

    /**
     * 更新时间
     */
    private Date updateTime;

    /**
     * 是否落后于图片当前修订号
     */
    private boolean stale;

    /**
     * 图片当前修订号
     */
    private Integer revision;

    /**
     * 当前标签
     */
    private java.util.List<String> tags;

    /**
     * 当前分类
     */
    private String category;

    /**
     * 当前图片的标签和分类关系数
     */
    private Integer relationCount;

    /**
     * 前端兼容字段：失败原因
     */
    private String error;

    /**
     * 前端兼容字段：更新时间
     */
    private Date updatedAt;

    /**
     * 前端兼容字段：更新时间
     */
    private Date updatedTime;

    /**
     * 空间名称，当前基础实现可为空
     */
    private String spaceName;

    private static final long serialVersionUID = 1L;
}
