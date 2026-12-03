package com.rq.tuyunthinktank.model;

import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.enums.PictureReviewStatusEnum;

/** 图片是否对外发布的统一判断。 */
public final class PicturePublicationRules {

    private PicturePublicationRules() {
    }

    public static boolean isPublished(Picture picture) {
        return picture != null
                && !Integer.valueOf(1).equals(picture.getIsDraft())
                && Integer.valueOf(PictureReviewStatusEnum.PASS.getValue()).equals(picture.getReviewStatus());
    }
}