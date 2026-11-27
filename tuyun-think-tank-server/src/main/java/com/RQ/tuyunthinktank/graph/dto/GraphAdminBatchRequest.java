package com.RQ.tuyunthinktank.graph.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 管理端图谱批量同步请求
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphAdminBatchRequest implements Serializable {

    /**
     * 图片 ID 列表
     */
    private List<Long> pictureIds;

    /**
     * 单张图片 ID，兼容前端单图提交
     */
    private Long pictureId;

    /**
     * 是否强制同步
     */
    private Boolean force;

    private static final long serialVersionUID = 1L;
}
