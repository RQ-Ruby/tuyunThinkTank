package com.rq.tuyunthinktank.vector.admin;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 向量索引管理查询条件。
 */
@Data
public class VectorIndexQueryRequest implements Serializable {

    private long current = 1;
    private int pageSize = 10;
    private Long spaceId;
    private String status;
    private String modelVersion;
    private String searchText;
    private List<Long> pictureIds;

    private static final long serialVersionUID = 1L;
}
