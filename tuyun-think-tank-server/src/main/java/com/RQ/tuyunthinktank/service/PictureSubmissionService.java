package com.RQ.tuyunthinktank.service;

import com.RQ.tuyunthinktank.model.dto.picture.PictureReviewRequest;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.PictureSubmission;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.vo.PictureSubmissionVO;
import com.baomidou.mybatisplus.extension.service.IService;

import java.util.List;

/**
 * description: 图片提交版本与审核流转服务
 *
 * @author richdu
 * @date 2026/11/27 15:34
 */
public interface PictureSubmissionService extends IService<PictureSubmission> {

    /**
     * 为当前图片创建一条提交记录
     *
     * @param picture   图片信息
     * @param requestId 提交幂等键
     * @param submitter 提交人
     * @return 新提交记录
     */
    PictureSubmission submitPicture(Picture picture, String requestId, User submitter);

    /**
     * 审核指定提交版本
     *
     * @param reviewRequest 审核请求
     * @param reviewer      审核人
     */
    void reviewSubmission(PictureReviewRequest reviewRequest, User reviewer);

    /**
     * 查询图片的全部提交记录
     *
     * @param pictureId 图片 id
     * @return 提交记录列表
     */
    List<PictureSubmissionVO> listByPictureId(Long pictureId);
}
