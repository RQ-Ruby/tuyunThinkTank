package com.RQ.tuyunthinktank.model.dto.picture;

import com.RQ.tuyunthinktank.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;
import java.util.List;

/**
 * @author RQ
 * @description 图片查询请求体，分页查询使用
 * @date 2025/6/13 下午3:01
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class PictureQueryRequest extends PageRequest implements Serializable {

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
     * 文件体积
     */
    private Long picSize;

    /**
     * 图片宽度
     */
    private Integer picWidth;

    /**
     * 图片高度
     */
    private Integer picHeight;

    /**
     * 图片比例
     */
    private Double picScale;
    /**
     * 空间 id
     */
    private Long spaceId;
    /**
     * 图片格式
     */
    private String picFormat;

    /**
     * 搜索词（同时搜名称、简介等）
     */
    private String searchText;

    /**
     * 用户 id
     */
    private Long userId;
    /**
     * 状态：0-待审核; 1-通过; 2-拒绝
     */
    private Integer reviewStatus;

    /**
     * 审核信息
     */
    private String reviewMessage;

    /**
     * 审核人 id
     */
    private Long reviewerId;
    /**
     * 空间 id 是否为 null
     */
    private boolean nullSpaceId;

    /**
     * 是否为草稿：0-已发布; 1-草稿
     */
    private Integer isDraft;

    /**
     * 内容风险级别
     */
    private String riskLevel;

    /**
     * 内容安全检测状态
     */
    private Integer detectionStatus;


    private static final long serialVersionUID = 1L;
}
