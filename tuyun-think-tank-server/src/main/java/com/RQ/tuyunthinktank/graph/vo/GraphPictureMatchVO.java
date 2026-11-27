package com.RQ.tuyunthinktank.graph.vo;

import com.RQ.tuyunthinktank.model.vo.PictureVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * description: 图谱检索到的图片及匹配理由
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@Data
public class GraphPictureMatchVO implements Serializable {

    /**
     * 已通过 MySQL 权限过滤的图片
     */
    private PictureVO picture;

    /**
     * 共同标签
     */
    private List<String> sharedTags;

    /**
     * 共同分类
     */
    private List<String> sharedCategories;

    /**
     * 图谱匹配分
     */
    private Integer score;

    /**
     * 中文匹配理由
     */
    private String reason;

    private static final long serialVersionUID = 1L;
}
