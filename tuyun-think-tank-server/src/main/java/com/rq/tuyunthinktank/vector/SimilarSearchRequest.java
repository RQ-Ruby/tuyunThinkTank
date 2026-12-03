package com.rq.tuyunthinktank.vector;

import com.rq.tuyunthinktank.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 以已有图片查找相似图片的请求。
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SimilarSearchRequest extends PageRequest implements Serializable {

    /**
     * 参考图片 ID。
     */
    private Long pictureId;

    /**
     * 可选的指定空间 ID。
     */
    private Long spaceId;

    private static final long serialVersionUID = 1L;
}