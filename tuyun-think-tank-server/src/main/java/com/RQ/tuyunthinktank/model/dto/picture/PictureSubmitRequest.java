package com.RQ.tuyunthinktank.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * description: 提交图片入库审核请求
 *
 * @author richdu
 * @date 2026/11/27 15:30
 */
@Data
public class PictureSubmitRequest implements Serializable {

    /**
     * 图片 id
     */
    private Long pictureId;

    /**
     * 提交幂等键，重复请求不会创建新版本
     */
    private String requestId;

    private static final long serialVersionUID = 1L;
}
