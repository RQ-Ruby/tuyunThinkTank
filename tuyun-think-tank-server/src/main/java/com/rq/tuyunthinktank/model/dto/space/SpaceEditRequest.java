package com.rq.tuyunthinktank.model.dto.space;

import lombok.Data;

import java.io.Serializable;

/**
 * 编辑空间请求
 * 仅允许用户编辑自己的空间名称与容量级别
 */
@Data
public class SpaceEditRequest implements Serializable {

    private Long id;

    private String spaceName;

    /**
     * 空间级别：0-普通版 1-专业版 2-旗舰版
     */
    private Integer spaceLevel;

    private static final long serialVersionUID = 1L;
}
