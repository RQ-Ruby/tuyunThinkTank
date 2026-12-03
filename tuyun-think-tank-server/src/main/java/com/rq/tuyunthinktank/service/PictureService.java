package com.rq.tuyunthinktank.service;

import com.rq.tuyunthinktank.ai.image.model.CreateOutPaintingTaskResponse;
import com.rq.tuyunthinktank.model.dto.picture.*;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.vo.PictureTagCategory;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import javax.servlet.http.HttpServletRequest;

/**
 * 针对表【picture(图片)】的数据库操作Service
 */
public interface PictureService extends IService<Picture> {
    /**
     * 校验图片信息
     */
    void validPicture(Picture picture);

    /**
     * 保存图片草稿，或保存并提交审核
     *
     * @param pictureEditRequest 图片编辑请求
     * @param loginUser          当前登录用户
     */
    void editPicture(PictureEditRequest pictureEditRequest, User loginUser);

    /**
     * 将已有图片提交审核
     *
     * @param pictureId 图片 id
     * @param requestId 提交幂等键
     * @param loginUser 当前登录用户
     * @return 提交记录 id
     */
    Long submitPicture(Long pictureId, String requestId, User loginUser);

    /**
     * 上传图片
     *
     * @param multipartFile
     * @param pictureUploadRequest
     * @param loginUser
     * @return
     */
    PictureVO uploadPicture(Object multipartFile,
                            PictureUploadRequest pictureUploadRequest,
                            User loginUser);

    /**
     * 分页查询
     */
    QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest);

    /**
     * 封装图片VO，单条数据脱敏
     */
    PictureTagCategory getPictureTagCategory();

    PictureVO getPictureVO(Picture picture, HttpServletRequest request);

    /**
     * 封装图片VO，分页数据脱敏
     */
    Page<PictureVO> getPictureVOPage(Page<Picture> picturePage);

    /**
     * 图片审核
     * @return: void
     */
    void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser);

    /**
     * 设置审核状态
     */
    //设置审核状态
    void setPictureReviewStatus(Picture picture, User loginUser);

    /**
     * @return
     * 批量抓取图片
     */
    int doPictureBatchUpload(PictureByBatchRequest pictureByBatchRequest, User loginUser);

    /**
     * 分页查询图片cache
     */
    Page<PictureVO> listPictureVOByPageWithCache(PictureQueryRequest pictureQueryRequest, HttpServletRequest request);

    /**
     * 校验空间权限
     */
    void checkSpaceAuth(Picture picture, User loginUser);

    /**
     * 删除图片
     */
    void deletePicture(Long pictureId, User loginUser);

    /**
     * 根据 ID 查询图片，带穿透和击穿保护
     */
    Picture getPictureByIdWithCache(Long pictureId);

    /**
     * 清理图片详情缓存
     */
    void invalidatePictureDetailCache(Long pictureId);

    /**
     * 使图片分页缓存整体失效
     */
    void invalidatePictureListCache();

    /**
     * 创建图片扩图任务
     */
    CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser);
}
