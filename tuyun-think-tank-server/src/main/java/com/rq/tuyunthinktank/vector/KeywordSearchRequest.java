package com.rq.tuyunthinktank.vector;

import com.rq.tuyunthinktank.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * 关键词搜索请求。
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class KeywordSearchRequest extends PageRequest implements Serializable {

    /**
     * 搜索词。
     */
    private String keyword;

    /**
     * 兼容前端已有字段名。
     */
    private String searchText;

    /**
     * 可选的指定空间 ID。
     */
    private Long spaceId;

    /**
     * 精确分类筛选。
     */
    private String category;

    /**
     * 需要同时命中的标签。
     */
    private List<String> tags;

    private static final long serialVersionUID = 1L;
}