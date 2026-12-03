package com.RQ.tuyunthinktank.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

@Data
public class PictureUploadRequest implements Serializable {

    /**
     * 图片id，如果是修改图片，需要传入图片id
     * @param: id
     */
    private Long id;

    //文件地址
    private String url;

    //图片名称
    private String picName;
    //图片空间id
    private Long spaceId;

    private static final long serialVersionUID = 1L;
}
