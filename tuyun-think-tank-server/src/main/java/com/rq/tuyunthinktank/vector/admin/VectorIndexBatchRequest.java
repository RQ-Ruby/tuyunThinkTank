package com.rq.tuyunthinktank.vector.admin;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 向量批量重算请求。
 */
@Data
public class VectorIndexBatchRequest implements Serializable {

    private Long pictureId;
    private List<Long> pictureIds;
    private boolean force;

    private static final long serialVersionUID = 1L;
}
