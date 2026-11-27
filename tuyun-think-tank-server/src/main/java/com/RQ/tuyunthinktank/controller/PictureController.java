package com.RQ.tuyunthinktank.controller;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.annotation.AuthCheck;
import com.RQ.tuyunthinktank.annotation.RateLimiter;
import com.RQ.tuyunthinktank.api.aliyunai.AliYunAiApi;
import com.RQ.tuyunthinktank.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.RQ.tuyunthinktank.api.aliyunai.model.GetOutPaintingTaskResponse;
import com.RQ.tuyunthinktank.api.vision.VisionAiApi;
import com.RQ.tuyunthinktank.api.vision.model.PictureRecognitionResult;
import com.RQ.tuyunthinktank.common.BaseResponse;
import com.RQ.tuyunthinktank.common.DeleteRequest;
import com.RQ.tuyunthinktank.common.ResultUtils;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.constant.UserConstant;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.manage.auth.SpaceUserAuthManager;
import com.RQ.tuyunthinktank.manage.auth.annotation.SaSpaceCheckPermission;
import com.RQ.tuyunthinktank.manage.auth.model.SpaceUserPermissionConstant;
import com.RQ.tuyunthinktank.manage.websocket.PictureEditHandler;
import com.RQ.tuyunthinktank.model.dto.picture.*;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.Space;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.enums.UserRoleEnum;
import com.RQ.tuyunthinktank.model.vo.PictureTagCategory;
import com.RQ.tuyunthinktank.model.vo.PictureRecognitionVO;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureSubmissionService;
import com.RQ.tuyunthinktank.service.SpaceService;
import com.RQ.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.beans.BeanUtils;
import org.springframework.util.DigestUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * @author RQ
 * @description 图片管理
 * @date 2025/6/12 下午2:53
 */
@RestController
@Slf4j
@RequestMapping("/picture")
public class PictureController {
    @Resource
    private PictureService pictureService;
    @Resource
    private UserService userService;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private SpaceService spaceService;
    @Resource
    private AliYunAiApi aliYunAiApi;
    @Resource
    private VisionAiApi visionAiApi;
    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;
    @Resource
    private PicturePermissionService picturePermissionService;
    @Resource
    private PictureSubmissionService pictureSubmissionService;
    @Resource
    private PictureEditHandler pictureEditHandler;

    @Resource
    private TuyunProperties tuyunProperties;



    /**
     * @description 图片上传（URL）
     * @author RQ
     * @date 2025/7/11 下午7:38
     */
    @PostMapping("/upload/url")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_UPLOAD)
    public BaseResponse<PictureVO> uploadPictureByUrl(
            @RequestBody PictureUploadRequest pictureUploadRequest,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        String fileUrl = pictureUploadRequest.getUrl();
        PictureVO pictureVO = pictureService.uploadPicture(fileUrl, pictureUploadRequest, loginUser);
        notifyPictureSaved(pictureVO, loginUser);
        return ResultUtils.success(pictureVO);
    }

    /**
     * @description 图片上传
     * @author RQ
     * @date 2025/6/12 下午2:53
     */
    @PostMapping("/upload")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_UPLOAD)
    public BaseResponse<PictureVO> uploadPicture(@RequestParam("file") MultipartFile file,
                                                 PictureUploadRequest pictureUploadRequest,
                                                 HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        PictureVO pictureVO = pictureService.uploadPicture(file, pictureUploadRequest, loginUser);
        notifyPictureSaved(pictureVO, loginUser);
        return ResultUtils.success(pictureVO);
    }

    /**
     * @description 图片删除
     * @author RQ
     * @date 2025/6/13 下午4:38
     */
    @PostMapping("/delete")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_DELETE)
    public BaseResponse<Boolean> deletePicture(@RequestBody DeleteRequest deleteRequest,
                                               HttpServletRequest request) {
        // 1. 参数校验（使用ThrowUtils统一校验逻辑）
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 2. 获取登录用户（带登录态校验）
        User loginUser = userService.getLoginUser(request);
        // 3. 校验图片存在性（使用NOT_FOUND_ERROR更准确）
        Long id = deleteRequest.getId();
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        //已经改为使用注解鉴权
        // 4. 权限校验（管理员或资源所有者）
        //pictureService.checkSpaceAuth(oldPicture, loginUser);
        // 5. 执行删除并校验结果
         pictureService.deletePicture(id, loginUser);

        log.info("图片删除成功 ID:{} 操作者:{}", id, loginUser.getId());
        return ResultUtils.success(true);
    }

    /**
     * @description 更新图片（仅管理员可用）
     * @author RQ
     * @date 2025/6/13 下午5:00
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updatePicture(@RequestBody PictureUpdateRequest pictureUpdateRequest,
                                               HttpServletRequest request) {
        // 1. 基础参数校验
        ThrowUtils.throwIf(pictureUpdateRequest == null || pictureUpdateRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 2. 获取登录用户（带权限校验）
        User loginUser = userService.getLoginUser(request);
        // 3. 转换DTO到实体
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureUpdateRequest, picture);
        // 处理标签列表转JSON字符串（保持与数据库格式一致）
        // 注意将 list 转为 string
        picture.setTags(JSONUtil.toJsonStr(pictureUpdateRequest.getTags()));
        // 4. 业务校验（包含权限校验）
        Picture oldPicture = pictureService.getById(picture.getId());

        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");

        pictureService.validPicture(picture);
        picture.setRevision(oldPicture.getRevision() == null ? 1 : oldPicture.getRevision() + 1);
        //4.补充审核参数
        pictureService.setPictureReviewStatus(picture, loginUser);
        // 6. 执行更新操作
        boolean result = pictureService.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片更新失败");
        pictureService.invalidatePictureDetailCache(picture.getId());
        pictureService.invalidatePictureListCache();

        log.info("图片更新成功 ID:{} 操作者:{}", picture.getId(), loginUser.getId());
        return ResultUtils.success(true);
    }

    /**
     * @description 根据 id 获取图片（仅管理员可用）
     * @author RQ
     * @date 2025/6/13 下午5:08
     */
    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Picture> getPictureById(long id, HttpServletRequest request) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR, "请求参数非法");
        // 查询缓存 / 数据库
        Picture picture = pictureService.getPictureByIdWithCache(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        // 获取封装类
        return ResultUtils.success(picture);
    }

    /**
     * @description 根据 id 获取图片（封装类）
     * @author RQ
     * @date 2025/6/13 下午5:09
     */
    @GetMapping("/get/vo")
    public BaseResponse<PictureVO> getPictureVOById(long id, HttpServletRequest request) {
        ThrowUtils.throwIf(id <= 0, ErrorCode.PARAMS_ERROR);
        // 查询缓存 / 数据库
        Picture picture = pictureService.getPictureByIdWithCache(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        User loginUser = getLoginUserOrNull(request);
        picturePermissionService.assertCanView(picture, loginUser);
        Space space = picture.getSpaceId() == null ? null : spaceService.getById(picture.getSpaceId());
        List<String> permissionList = spaceUserAuthManager.getPermissionList(space, loginUser);
        PictureVO pictureVO = pictureService.getPictureVO(picture, request);
        pictureVO.setPermissionList(permissionList);
        return ResultUtils.success(pictureVO);
    }

    /**
     * @description 分页获取图片列表（仅管理员可用）
     * @author RQ
     * @date 2025/6/13 下午5:18
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<Picture>> listPictureByPage(@RequestBody PictureQueryRequest pictureQueryRequest) {
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        //执行分页查询
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                //pictureService.getQueryWrapper()构建MyBatis-Plus查询条件
                pictureService.getQueryWrapper(pictureQueryRequest));
        return ResultUtils.success(picturePage);
    }

    /**
     * @description 分页获取图片列表（封装类）
     * @author RQ
     * @date 2025/6/13 下午6:16
     */
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<PictureVO>> listPictureVOByPage(@RequestBody PictureQueryRequest pictureQueryRequest, HttpServletRequest request) { // 移除 request 参数
        // 参数校验（增强健壮性）
        ThrowUtils.throwIf(pictureQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        ThrowUtils.throwIf(current <= 0 || size <= 0, ErrorCode.PARAMS_ERROR, "分页参数错误");
        ThrowUtils.throwIf(size > tuyunProperties.getBatch().getMaxPageSize(), ErrorCode.PARAMS_ERROR, "单页数量超过配置限制");
        // 空间权限校验
        Long spaceId = pictureQueryRequest.getSpaceId();
        User loginUser = getLoginUserOrNull(request);
// 公开图库
        if (spaceId == null) {
            // 普通用户默认只能查看已过审的公开数据
            pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            pictureQueryRequest.setIsDraft(0);
            pictureQueryRequest.setNullSpaceId(true);
        } else {
            picturePermissionService.assertCanViewSpace(spaceId, loginUser);
        }

        // 查询数据库
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                pictureService.getQueryWrapper(pictureQueryRequest));
        // 获取脱敏数据（包含关联用户信息）
        Page<PictureVO> voPage = pictureService.getPictureVOPage(picturePage);
        List<Picture> visiblePictures = picturePermissionService.filterViewable(picturePage.getRecords(), loginUser);
        if (visiblePictures.size() != picturePage.getRecords().size()) {
            Page<Picture> visiblePage = new Page<>(current, size, visiblePictures.size());
            visiblePage.setRecords(visiblePictures);
            voPage = pictureService.getPictureVOPage(visiblePage);
        }

        // 修改日志记录方式（移除登录用户依赖）
        log.info("图片分页查询成功 当前页:{}", current);
        return ResultUtils.success(voPage);
    }

    /**
     * 分页获取当前用户上传的图片，包含草稿和退回版本
     */
    @PostMapping("/my/list/page")
    public BaseResponse<Page<PictureVO>> listMyPictureByPage(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                             HttpServletRequest request) {
        ThrowUtils.throwIf(pictureQueryRequest == null, ErrorCode.PARAMS_ERROR, "请求参数不能为空");
        User loginUser = userService.getLoginUser(request);
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        ThrowUtils.throwIf(current <= 0 || size <= 0, ErrorCode.PARAMS_ERROR, "分页参数错误");
        ThrowUtils.throwIf(size > tuyunProperties.getBatch().getMaxPageSize(), ErrorCode.PARAMS_ERROR, "单页数量超过配置限制");
        pictureQueryRequest.setUserId(loginUser.getId());
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                pictureService.getQueryWrapper(pictureQueryRequest));
        return ResultUtils.success(pictureService.getPictureVOPage(picturePage));
    }

    /**
     * @description 编辑图片(创建者或管理员)
     * @author RQ
     * @date 2025/6/13 下午6:58
     */
    @PostMapping("/edit")
    @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
    public BaseResponse<Boolean> editPicture(@RequestBody PictureEditRequest pictureEditRequest,
                                             HttpServletRequest request) {
        ThrowUtils.throwIf(pictureEditRequest == null || pictureEditRequest.getId() == null
                        || pictureEditRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        User loginUser = userService.getLoginUser(request);
        pictureService.editPicture(pictureEditRequest, loginUser);
        Picture updatedPicture = pictureService.getById(pictureEditRequest.getId());
        notifyPictureSaved(com.RQ.tuyunthinktank.model.vo.PictureVO.objToVo(updatedPicture), loginUser);
        log.info("图片编辑成功 ID:{} 操作者:{}", pictureEditRequest.getId(), loginUser.getId());
        return ResultUtils.success(true);
    }


    /**
     * @description 分页获取图片列表cache（封装类）
     * @author RQ
     * @date 2025/7/19 下午5:12
     */

    @Deprecated
    @PostMapping("/list/page/vo/cache")
    public BaseResponse<Page<PictureVO>> listPictureVOByPageWithCache(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                                      HttpServletRequest request) {
        // 调用 Service 层方法
        Page<PictureVO> pictureVOPage = pictureService.listPictureVOByPageWithCache(pictureQueryRequest, request);
        return ResultUtils.success(pictureVOPage);
    }


    /**
     * @description 图片审核
     * @author RQ
     * @date 2025/7/8 上午10:15
     */
    @PostMapping("/review")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> doPictureReview(@RequestBody PictureReviewRequest pictureReviewRequest,
                                                 HttpServletRequest request) {
        ThrowUtils.throwIf(pictureReviewRequest == null || pictureReviewRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        User loginUser = userService.getLoginUser(request);
        pictureService.doPictureReview(pictureReviewRequest, loginUser);
        pictureService.invalidatePictureDetailCache(pictureReviewRequest.getId());

        return ResultUtils.success(true);
    }

    /**
     * 查询图片的历次提交记录
     */
    @GetMapping("/submission/list")
    public BaseResponse<List<com.RQ.tuyunthinktank.model.vo.PictureSubmissionVO>> listPictureSubmissions(
            long pictureId, HttpServletRequest request) {
        ThrowUtils.throwIf(pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        User loginUser = userService.getLoginUser(request);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        ThrowUtils.throwIf(!UserRoleEnum.ADMIN.getValue().equals(loginUser.getUserRole())
                        && !picturePermissionService.canEdit(picture, loginUser),
                ErrorCode.NO_AUTH_ERROR, "没有查看提交记录的权限");
        return ResultUtils.success(pictureSubmissionService.listByPictureId(pictureId));
    }

    /**
     * 将已有图片提交审核
     */
    @PostMapping("/submission/submit")
    public BaseResponse<Long> submitPicture(@RequestBody PictureSubmitRequest pictureSubmitRequest,
                                            HttpServletRequest request) {
        ThrowUtils.throwIf(pictureSubmitRequest == null || pictureSubmitRequest.getPictureId() == null,
                ErrorCode.PARAMS_ERROR, "图片 ID 不能为空");
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(pictureService.submitPicture(pictureSubmitRequest.getPictureId(),
                pictureSubmitRequest.getRequestId(), loginUser));
    }


    /**
     * @description 抓取图片
     * @author RQ
     * @date 2025/7/17 上午9:43
     */
    @PostMapping("/upload/batch")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Integer> doPictureBatch(@RequestBody PictureByBatchRequest pictureByBatchRequest,
                                                HttpServletRequest request) {
        ThrowUtils.throwIf(pictureByBatchRequest == null || pictureByBatchRequest.getSearchText() == null,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        User loginUser = userService.getLoginUser(request);
        int uploadCount = pictureService.doPictureBatchUpload(pictureByBatchRequest, loginUser);

        return ResultUtils.success(uploadCount);
    }


    @GetMapping("/tag_category")
    public BaseResponse<PictureTagCategory> listPictureTagCategory() {
        PictureTagCategory pictureTagCategory = new PictureTagCategory();
        List<String> tagList = Arrays.asList("热门", "搞笑", "生活", "高清", "艺术", "校园", "背景", "简历", "创意");
        List<String> categoryList = Arrays.asList("模板", "电商", "表情包", "素材", "海报");
        pictureTagCategory.setTagList(tagList);
        pictureTagCategory.setCategoryList(categoryList);
        return ResultUtils.success(pictureTagCategory);
    }

    /**
     * 一次调用识别图片简介、候选标签和建议分类
     */
    @PostMapping("/recognize")
    @AuthCheck(mustRole = "user")
    @RateLimiter(key = "recognizePicture", time = 60, count = 20)
    public BaseResponse<PictureRecognitionVO> recognizePicture(@RequestBody PictureRecognizeRequest recognizeRequest,
                                                               HttpServletRequest request) {
        ThrowUtils.throwIf(recognizeRequest == null || StrUtil.isBlank(recognizeRequest.getUrl()),
                ErrorCode.PARAMS_ERROR, "图片地址不能为空");
        User loginUser = userService.getLoginUser(request);
        String imageUrl = recognizeRequest.getUrl();
        if (recognizeRequest.getPictureId() != null) {
            Picture picture = pictureService.getById(recognizeRequest.getPictureId());
            ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
            picturePermissionService.assertCanView(picture, loginUser);
            imageUrl = picture.getUrl();
        }
        ThrowUtils.throwIf(StrUtil.isBlank(imageUrl), ErrorCode.PARAMS_ERROR, "图片地址不能为空");
        ThrowUtils.throwIf(imageUrl.length() > 512, ErrorCode.PARAMS_ERROR, "图片地址过长");
        PictureRecognitionResult result = visionAiApi.recognizePicture(imageUrl);
        PictureRecognitionVO vo = new PictureRecognitionVO();
        BeanUtils.copyProperties(result, vo);
        return ResultUtils.success(vo);
    }
   /**
    * @description 创建 AI 扩图任务
    * @author RQ
    * @date 2025/9/24 下午1:48
    */
   @PostMapping("/out_painting/create_task")
   @SaSpaceCheckPermission(value = SpaceUserPermissionConstant.PICTURE_EDIT)
   // 60 秒内最多 10 次，防止恶意刷接口
   @RateLimiter(key = "createOutPainting", time = 60, count = 10)
   public BaseResponse<CreateOutPaintingTaskResponse> createPictureOutPaintingTask(
           @RequestBody(required = true) CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest,
           HttpServletRequest request) {
       // 1. 校验请求参数：确保请求体和图片 ID 不为空
       ThrowUtils.throwIf(createPictureOutPaintingTaskRequest == null,
               ErrorCode.PARAMS_ERROR, "请求参数不能为空");
       ThrowUtils.throwIf(createPictureOutPaintingTaskRequest.getPictureId() == null,
               ErrorCode.PARAMS_ERROR, "图片 ID 不能为空");

       // 2. 获取当前登录用户（权限校验）
       User loginUser = userService.getLoginUser(request);

       // 3. 调用业务服务层创建扩图任务
       CreateOutPaintingTaskResponse response = pictureService.createPictureOutPaintingTask(
               createPictureOutPaintingTaskRequest, loginUser);

       // 4. 返回成功响应
       return ResultUtils.success(response);
   }

    /**
     * @description 查询 AI 扩图任务
     * @author RQ
     * @date 2025/9/24 下午1:48
     */
    @GetMapping("/out_painting/get_task")
    public BaseResponse<GetOutPaintingTaskResponse> getPictureOutPaintingTask(String taskId) {
        //1. 校验参数
        ThrowUtils.throwIf(StrUtil.isBlank(taskId), ErrorCode.PARAMS_ERROR);
        // 2. 调用 AI 服务查询任务状态
        GetOutPaintingTaskResponse task = aliYunAiApi.getOutPaintingTask(taskId);
        // 3.校验任务是否存在
        ThrowUtils.throwIf(task == null, ErrorCode.PARAMS_ERROR, "任务不存在");
        return ResultUtils.success(task);
    }

    /**
     * 游客访问公共图库时允许没有登录态，其他场景由权限服务继续判断
     */
    private User getLoginUserOrNull(HttpServletRequest request) {
        try {
            return userService.getLoginUser(request);
        } catch (BusinessException ignored) {
            return null;
        }
    }

    private void notifyPictureSaved(com.RQ.tuyunthinktank.model.vo.PictureVO picture, User loginUser) {
        if (picture == null || picture.getId() == null) {
            return;
        }
        try {
            pictureEditHandler.broadcastPictureSaved(picture.getId(), loginUser, picture.getRevision());
        } catch (Exception e) {
            log.warn("广播图片保存通知失败，pictureId={}", picture.getId(), e);
        }
    }

}
