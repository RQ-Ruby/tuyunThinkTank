package com.RQ.tuyunthinktank.model;

import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PicturePublicationRulesTest {

    @Test
    void onlyApprovedNonDraftPictureIsPublished() {
        Picture picture = new Picture();
        picture.setIsDraft(0);
        picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        assertTrue(PicturePublicationRules.isPublished(picture));
    }

    @Test
    void nullDraftAndRejectedPictureAreNotPublished() {
        assertFalse(PicturePublicationRules.isPublished(null));

        Picture draft = new Picture();
        draft.setIsDraft(1);
        draft.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
        assertFalse(PicturePublicationRules.isPublished(draft));

        Picture rejected = new Picture();
        rejected.setIsDraft(0);
        rejected.setReviewStatus(PictureReviewStatusEnum.REJECT.getValue());
        assertFalse(PicturePublicationRules.isPublished(rejected));
    }
}