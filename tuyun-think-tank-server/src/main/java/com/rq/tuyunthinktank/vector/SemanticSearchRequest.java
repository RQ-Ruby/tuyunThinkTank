package com.rq.tuyunthinktank.vector;

import com.rq.tuyunthinktank.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 画面描述语义搜索请求。
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SemanticSearchRequest extends PageRequest implements Serializable {

    /**
     * 画面描述文本。
     */
    private String query;

    /**
     * 兼容前端已有字段名。
     */
    private String searchText;

    /**
     * 可选的指定空间 ID。
     */
    private Long spaceId;

    /**
     * 是否启用大模型综合检索。
     */
    private Boolean aiEnabled;

    private static final long serialVersionUID = 1L;
}
