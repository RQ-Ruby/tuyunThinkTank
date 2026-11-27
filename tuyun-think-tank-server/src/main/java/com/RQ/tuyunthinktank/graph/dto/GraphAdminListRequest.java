package com.RQ.tuyunthinktank.graph.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * description: 管理端图谱同步列表请求
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphAdminListRequest implements Serializable {

    /**
     * 当前页号
     */
    private int current = 1;

    /**
     * 每页数量
     */
    private int pageSize = 20;

    /**
     * 同步状态
     */
    private String status;

    /**
     * 空间 ID
     */
    private Long spaceId;

    /**
     * 图片名称或 ID 关键词
     */
    private String searchText;

    private static final long serialVersionUID = 1L;
}
