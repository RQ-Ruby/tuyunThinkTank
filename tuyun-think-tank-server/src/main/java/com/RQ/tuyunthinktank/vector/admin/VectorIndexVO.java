package com.RQ.tuyunthinktank.vector.admin;

import com.RQ.tuyunthinktank.model.vo.PictureVO;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 向量索引管理行。
 */
@Data
public class VectorIndexVO implements Serializable {

    private Long id;
    private Long pictureId;
    private PictureVO picture;
    private Long spaceId;
    private String spaceName;
    private Integer revision;
    private String modelVersion;
    private String status;
    private String error;
    private Date updatedAt;
    private Date createTime;

    private static final long serialVersionUID = 1L;
}
