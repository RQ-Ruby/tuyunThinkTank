package com.RQ.tuyunthinktank.graph;

import lombok.Data;

import java.util.Date;

/**
 * description: picture_index_sync 中 GRAPH 目标的同步记录
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphSyncRecord {

    /**
     * 图片 ID
     */
    private Long pictureId;

    /**
     * 期望同步的修订号
     */
    private Integer desiredRevision;

    /**
     * 已成功同步的修订号
     */
    private Integer processedRevision;

    /**
     * 同步状态
     */
    private String status;

    /**
     * 失败原因
     */
    private String errorMessage;

    /**
     * 更新时间
     */
    private Date updateTime;
}
