package com.rq.tuyunthinktank.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * description: 图片 AI 识别请求
 *
 */
@Data
public class PictureRecognizeRequest implements Serializable {

    /**
     * 图片 id，传入时由服务端校验查看权限并使用当前图片地址
     */
    private Long pictureId;

    /**
     * 图片地址
     */
    private String url;

    private static final long serialVersionUID = 1L;
}
