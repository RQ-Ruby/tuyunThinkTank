package com.RQ.tuyunthinktank.model.dto.picture;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * @author RQ
 * @description 图片修改请求体，普通用户修改图片信息使用，范围更小
 * @date 2025/6/13 下午2:59
 */
@Data
public class PictureEditRequest implements Serializable {

    /**
     * id
     */
    private Long id;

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
     * 标签
     */
    private List<String> tags;

    /**
     * 是否在保存后立即提交审核
     */
    private Boolean submitReview;

    /**
     * 提交幂等键，重复请求不会创建新版本
     */
    private String submissionRequestId;

    private static final long serialVersionUID = 1L;
}
