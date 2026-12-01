package com.RQ.tuyunthinktank.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.RQ.tuyunthinktank.api.aliyunai.AliYunAiApi;
import com.RQ.tuyunthinktank.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.RQ.tuyunthinktank.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.RQ.tuyunthinktank.common.LocalCacheManager;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.manage.FileManage;
import com.RQ.tuyunthinktank.manage.auth.SpaceUserAuthManager;
import com.RQ.tuyunthinktank.manage.auth.model.SpaceUserPermissionConstant;
import com.RQ.tuyunthinktank.manage.upload.FilePictureUpload;
import com.RQ.tuyunthinktank.manage.upload.UrlPictureUpload;
import com.RQ.tuyunthinktank.mapper.PictureMapper;
import com.RQ.tuyunthinktank.model.dto.file.UploadPictureResult;
import com.RQ.tuyunthinktank.model.dto.picture.*;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.PictureSubmission;
import com.RQ.tuyunthinktank.model.entity.Space;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.enums.PictureReviewStatusEnum;
import com.RQ.tuyunthinktank.model.vo.PictureTagCategory;
import com.RQ.tuyunthinktank.model.vo.PictureVO;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureSubmissionService;
import com.RQ.tuyunthinktank.service.PictureIndexSyncService;
import com.RQ.tuyunthinktank.service.SpaceService;
import com.RQ.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;



/**
 * @author RQ
 * @description 针对表【picture(图片)】的数据库操作Service实现
 * @createDate 2025-06-08 21:53:08
 */
@Slf4j
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureService {

    @Resource
    private FileManage fileManage;
    @Resource
    private UserService userService;
    @Resource
    private FilePictureUpload filePictureUpload;
    @Resource
    private UrlPictureUpload urlPictureUpload;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private LocalCacheManager localCacheManager;
    @Resource
    private SpaceService spaceService;
    @Resource
    private SpaceUserAuthManager spaceUserAuthManager;
    @Resource
    private PicturePermissionService picturePermissionService;
    @Resource
    private PictureSubmissionService pictureSubmissionService;

    @Resource
    private PictureIndexSyncService pictureIndexSyncService;
    @Resource
    private TransactionTemplate transactionTemplate;
    @Resource
    private AliYunAiApi aliYunAiApi;

    @Resource
    private TuyunProperties tuyunProperties;

    private static final String PICTURE_DETAIL_CACHE_KEY_PREFIX = "tuyun:picture:detail:";
    private static final String PICTURE_LIST_CACHE_VERSION_KEY = "tuyun:picture:list:version";
    private static final String PICTURE_DETAIL_LOCK_KEY_PREFIX = "tuyun:picture:detail:lock:";
    private static final String PICTURE_ID_BLOOM_FILTER_KEY = "tuyun:picture:id:bloom";
    private static final String PICTURE_ID_BLOOM_FILTER_INIT_KEY = "tuyun:picture:id:bloom:init";
    private static final String PICTURE_ID_BLOOM_FILTER_INIT_LOCK_KEY = "tuyun:picture:id:bloom:init:lock";
    private static final String CACHE_NULL_VALUE = "NULL";


    /**
     * @description 校验图片信息
     * @author RQ
     * @date 2025/6/13 下午3:52
     */
    public void validPicture(Picture picture) {
        // 1. 基础空值校验
        ThrowUtils.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "图片信息为空");

        // 2. 关键字段存在性校验
        Long id = picture.getId();
        String introduction = picture.getIntroduction();
        String url = picture.getUrl();

        // 3. 更新操作校验规则（ID必须存在）
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR, "更新操作需要图片ID");

        // 4. 内容长度校验（与数据库字段长度约束保持一致）
        // 简介最大支持8192字符（8KB文本）
        ThrowUtils.throwIf(StrUtil.isNotBlank(introduction) && introduction.length() > 8192,
                ErrorCode.PARAMS_ERROR, "简介长度超过8KB限制");

        // 5. URL格式校验（2048字符适配主流浏览器URL长度限制）
        ThrowUtils.throwIf(StrUtil.isNotBlank(url) && url.length() > 2048,
                ErrorCode.PARAMS_ERROR, "图片地址超过2048字符限制");
    }

    /**
     * 保存图片元数据，并在需要时立即提交审核
     */
    @Override
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public void editPicture(PictureEditRequest pictureEditRequest, User loginUser) {
        ThrowUtils.throwIf(pictureEditRequest == null || pictureEditRequest.getId() == null,
                ErrorCode.PARAMS_ERROR, "请求参数非法");
        Picture lockedPicture = this.lambdaQuery()
                .eq(Picture::getId, pictureEditRequest.getId())
                .last("FOR UPDATE")
                .one();
        ThrowUtils.throwIf(lockedPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        picturePermissionService.assertCanEdit(lockedPicture, loginUser);

        Picture updatePicture = new Picture();
        BeanUtils.copyProperties(pictureEditRequest, updatePicture);
        updatePicture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        updatePicture.setEditTime(new Date());
        updatePicture.setRevision(nullToInt(lockedPicture.getRevision()) + 1);
        if (!Boolean.TRUE.equals(pictureEditRequest.getSubmitReview())) {
            updatePicture.setIsDraft(1);
        }
        validPicture(updatePicture);
        boolean updated = this.updateById(updatePicture);
        ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "图片保存失败");

        if (Boolean.TRUE.equals(pictureEditRequest.getSubmitReview())) {
            pictureSubmissionService.submitPicture(updatePicture, pictureEditRequest.getSubmissionRequestId(), loginUser);
        }
        invalidatePictureDetailCache(updatePicture.getId());
        invalidatePictureListCache();
        pictureIndexSyncService.enqueueAfterCommit(updatePicture.getId(), updatePicture.getRevision(),
                PictureIndexSyncService.allTargets());
    }

    /**
     * 将已有图片提交审核
     */
    @Override
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public Long submitPicture(Long pictureId, String requestId, User loginUser) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        Picture picture = this.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        picturePermissionService.assertCanEdit(picture, loginUser);
        PictureSubmission submission = pictureSubmissionService.submitPicture(picture, requestId, loginUser);
        invalidatePictureDetailCache(pictureId);
        invalidatePictureListCache();
        return submission.getId();
    }


    /**
     * @description 上传图片
     * @author RQ
     * @date 2025/6/13 下午3:51
     */
    @Override
    public PictureVO uploadPicture(Object multipartFile, PictureUploadRequest pictureUploadRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(pictureUploadRequest == null, ErrorCode.PARAMS_ERROR, "上传参数不能为空");

        // 替换图片时以原图片归属为准，避免前端漏传空间 ID 或把作者改成当前编辑者
        Long id = pictureUploadRequest.getId();
        Picture oldPicture = null;
        Long spaceId = pictureUploadRequest.getSpaceId();
        if (id != null) {
            oldPicture = this.getById(id);
            ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
            picturePermissionService.assertCanEdit(oldPicture, loginUser);
            ThrowUtils.throwIf(spaceId != null && !spaceId.equals(oldPicture.getSpaceId()),
                    ErrorCode.PARAMS_ERROR, "图片空间不一致");
            spaceId = oldPicture.getSpaceId();
            invalidatePictureDetailCache(id);
        } else if (spaceId != null) {
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(!spaceUserAuthManager.hasPermission(space, loginUser,
                            SpaceUserPermissionConstant.PICTURE_UPLOAD),
                    ErrorCode.NO_AUTH_ERROR, "没有空间上传权限");
            ThrowUtils.throwIf(nullToZero(space.getTotalCount()) >= nullToZero(space.getMaxCount()),
                    ErrorCode.OPERATION_ERROR, "空间条数不足");
            ThrowUtils.throwIf(nullToZero(space.getTotalSize()) >= nullToZero(space.getMaxSize()),
                    ErrorCode.OPERATION_ERROR, "空间大小不足");
        }

        // 按照空间或用户目录存放文件
        String originalFilename;
        if (spaceId == null) {
            originalFilename = String.format("public/%s", loginUser.getId());
        } else {
            originalFilename = String.format("space/%s", spaceId);
        }
        UploadPictureResult uploadPictureResult = null;
        if (multipartFile instanceof MultipartFile) {
            uploadPictureResult = filePictureUpload.uploadPicture(multipartFile, originalFilename);
        } else if (multipartFile instanceof String) {
            uploadPictureResult = urlPictureUpload.uploadPicture(multipartFile, originalFilename);
        } else {
            ThrowUtils.throwIf(true, ErrorCode.PARAMS_ERROR, "上传文件类型错误");
        }

        Picture picture = getPic(loginUser, uploadPictureResult, id, oldPicture);

        String picName = uploadPictureResult.getPicName();
        if (StrUtil.isNotBlank(pictureUploadRequest.getPicName())) {
            picName = pictureUploadRequest.getPicName();
        } else if (oldPicture != null && StrUtil.isNotBlank(oldPicture.getName())) {
            picName = oldPicture.getName();
        }

        picture.setName(picName);
        picture.setSpaceId(spaceId);
        if (id == null) {
            picture.setIsDraft(1);
            picture.setRevision(0);
        }
        setPictureReviewStatus(picture, loginUser);

        Long finalSpaceId = spaceId;
        Picture finalOldPicture = oldPicture;
        Long finalId = id;
        String replacementRequestId = UUID.randomUUID().toString();
        transactionTemplate.execute(status -> {
            if (finalId != null) {
                // 锁定图片行，保证并发替换时修订号不会丢失，额度只按新旧大小差额调整
                Picture lockedPicture = this.lambdaQuery()
                        .eq(Picture::getId, finalId)
                        .last("FOR UPDATE")
                        .one();
                ThrowUtils.throwIf(lockedPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
                picturePermissionService.assertCanEdit(lockedPicture, loginUser);
                picture.setRevision(nullToInt(lockedPicture.getRevision()) + 1);
                boolean result = this.updateById(picture);
                ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片替换失败");
                if (finalSpaceId != null) {
                    Space lockedSpace = spaceService.lambdaQuery()
                            .eq(Space::getId, finalSpaceId)
                            .last("FOR UPDATE")
                            .one();
                    ThrowUtils.throwIf(lockedSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
                    long delta = nullToZero(picture.getPicSize()) - nullToZero(lockedPicture.getPicSize());
                    ThrowUtils.throwIf(delta > 0 && nullToZero(lockedSpace.getTotalSize()) + delta > nullToZero(lockedSpace.getMaxSize()),
                            ErrorCode.OPERATION_ERROR, "空间大小不足");
                    if (delta != 0) {
                        boolean update = spaceService.lambdaUpdate()
                                .eq(Space::getId, finalSpaceId)
                                .setSql("totalSize = totalSize + " + delta)
                                .update();
                        ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
                    }
                }
                // 替换文件属于一次新的图片版本，自动登记本次入库申请
                pictureSubmissionService.submitPicture(picture, replacementRequestId, loginUser);
            } else {
                boolean result = this.save(picture);
                ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "图片上传失败");
                if (!addPictureIdToBloomFilter(picture.getId())) {
                    resetPictureIdBloomFilter();
                }
                if (finalSpaceId != null) {
                    Space lockedSpace = spaceService.lambdaQuery()
                            .eq(Space::getId, finalSpaceId)
                            .last("FOR UPDATE")
                            .one();
                    ThrowUtils.throwIf(lockedSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
                    ThrowUtils.throwIf(nullToZero(lockedSpace.getTotalCount()) + 1 > nullToZero(lockedSpace.getMaxCount()),
                            ErrorCode.OPERATION_ERROR, "空间条数不足");
                    ThrowUtils.throwIf(nullToZero(lockedSpace.getTotalSize()) + nullToZero(picture.getPicSize())
                                    > nullToZero(lockedSpace.getMaxSize()),
                            ErrorCode.OPERATION_ERROR, "空间大小不足");
                    boolean update = spaceService.lambdaUpdate()
                            .eq(Space::getId, finalSpaceId)
                            .setSql("totalSize = totalSize + " + nullToZero(picture.getPicSize()))
                            .setSql("totalCount = totalCount + 1")
                            .update();
                    ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
                }
            }
            return picture;
        });

        if (finalOldPicture != null && !Objects.equals(finalOldPicture.getUrl(), picture.getUrl())) {
            fileManage.clearPictureFile(finalOldPicture);
        }
        if (finalId != null) {
            invalidatePictureDetailCache(finalId);
        }
        invalidatePictureListCache();
        return PictureVO.objToVo(picture);
    }

    /**
     * @description 构造要入库的图片信息
     * @author RQ
     * @date 2025/6/12 下午3:22
     */
    private static Picture getPic(User loginUser, UploadPictureResult uploadPictureResult, Long id, Picture oldPicture) {
        Picture picture = new Picture();
        // 构造要入库的图片信息
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setThumbnailUrl(uploadPictureResult.getThumbnailUrl());

        picture.setUrl(uploadPictureResult.getUrl());
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setUserId(oldPicture == null ? loginUser.getId() : oldPicture.getUserId());
        //6.如果 pictureId 不为空，表示更新，否则是新增
        if (id != null) {
            // 如果是更新，需要补充 id 和编辑时间
            picture.setId(id);
            picture.setEditTime(new Date());
        }
        return picture;
    }

    private static long nullToZero(Long value) {
        return value == null ? 0L : value;
    }

    private static int nullToInt(Integer value) {
        return value == null ? 0 : value;
    }

    /**
     * @description 分页查询
     * @author RQ
     * @date 2025/6/13 下午3:19
     */
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (pictureQueryRequest == null) {
            return queryWrapper;
        }
        // 构建查询条件（ 根据 reviewStatus、reviewMessage 和 reviewerId 进行查询）
        Integer reviewStatus = pictureQueryRequest.getReviewStatus();
        String reviewMessage = pictureQueryRequest.getReviewMessage();
        Long reviewerId = pictureQueryRequest.getReviewerId();
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewStatus), "reviewStatus", reviewStatus);
        queryWrapper.like(StrUtil.isNotBlank(reviewMessage), "reviewMessage", reviewMessage);
        queryWrapper.eq(ObjUtil.isNotEmpty(reviewerId), "reviewerId", reviewerId);

        // 从请求对象中提取查询参数
        Long id = pictureQueryRequest.getId();
        String name = pictureQueryRequest.getName();
        String introduction = pictureQueryRequest.getIntroduction();
        String category = pictureQueryRequest.getCategory();
        List<String> tags = pictureQueryRequest.getTags();
        Long picSize = pictureQueryRequest.getPicSize();
        Integer picWidth = pictureQueryRequest.getPicWidth();
        Integer picHeight = pictureQueryRequest.getPicHeight();
        Double picScale = pictureQueryRequest.getPicScale();
        String picFormat = pictureQueryRequest.getPicFormat();
        String searchText = pictureQueryRequest.getSearchText();
        Long userId = pictureQueryRequest.getUserId();
        String sortField = pictureQueryRequest.getSortField();
        String sortOrder = pictureQueryRequest.getSortOrder();
        Long spaceId = pictureQueryRequest.getSpaceId();
        boolean nullSpaceId = pictureQueryRequest.isNullSpaceId();
        Integer isDraft = pictureQueryRequest.getIsDraft();
        String riskLevel = pictureQueryRequest.getRiskLevel();
        Integer detectionStatus = pictureQueryRequest.getDetectionStatus();

        // 多字段联合搜索：在名称和简介字段中进行模糊查询
        if (StrUtil.isNotBlank(searchText)) {
            queryWrapper.and(qw -> qw.like("name", searchText)
                    .or()
                    .like("introduction", searchText));
        }

        // 添加精确匹配条件
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id);  // 图片ID精确匹配
        queryWrapper.eq(ObjUtil.isNotEmpty(userId), "userId", userId);  // 用户ID精确匹配

        // 添加模糊匹配条件
        queryWrapper.like(StrUtil.isNotBlank(name), "name", name);  // 图片名称模糊查询
        queryWrapper.like(StrUtil.isNotBlank(introduction), "introduction", introduction);  // 简介模糊查询
        queryWrapper.like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat);  // 图片格式模糊查询

        // 分类精确匹配
        queryWrapper.eq(StrUtil.isNotBlank(category), "category", category);

        // 图片属性精确匹配
        queryWrapper.eq(ObjUtil.isNotEmpty(picWidth), "picWidth", picWidth);  // 图片宽度
        queryWrapper.eq(ObjUtil.isNotEmpty(picHeight), "picHeight", picHeight);  // 图片高度
        queryWrapper.eq(ObjUtil.isNotEmpty(picSize), "picSize", picSize);  // 图片大小（字节）
        queryWrapper.eq(ObjUtil.isNotEmpty(picScale), "picScale", picScale);  // 图片比例
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId);
        queryWrapper.isNull(nullSpaceId, "spaceId");
        queryWrapper.eq(StrUtil.isNotBlank(riskLevel), "riskLevel", riskLevel);
        queryWrapper.eq(ObjUtil.isNotEmpty(detectionStatus), "detectionStatus", detectionStatus);
        if (ObjUtil.isNotEmpty(isDraft)) {
            if (Integer.valueOf(0).equals(isDraft)) {
                queryWrapper.and(qw -> qw.eq("isDraft", 0).or().isNull("isDraft"));
            } else {
                queryWrapper.eq("isDraft", isDraft);
            }
        }

        // 处理标签数组查询（JSON数组存储方式）
        if (CollUtil.isNotEmpty(tags)) {
            for (String tag : tags) {
                // 使用JSON格式匹配标签
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }

        // 添加排序条件（支持升序/降序）
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField),
                sortOrder.equals("ascend"),  // 判断排序方向
                sortField);  // 排序字段

        // 排序
        queryWrapper.orderBy(StrUtil.isNotEmpty(sortField), sortOrder.equals("ascend"), sortField);
        return queryWrapper;
    }

    @Override
    public PictureTagCategory getPictureTagCategory() {
        List<Picture> pictures = list(new QueryWrapper<Picture>()
                .select("category", "tags")
                .eq("isDelete", 0));
        Map<String, Integer> categoryCounts = new HashMap<>();
        Map<String, Integer> tagCounts = new HashMap<>();
        for (Picture picture : pictures) {
            if (picture == null) {
                continue;
            }
            if (StrUtil.isNotBlank(picture.getCategory())) {
                categoryCounts.merge(picture.getCategory().trim(), 1, Integer::sum);
            }
            if (StrUtil.isBlank(picture.getTags())) {
                continue;
            }
            try {
                List<String> tags = JSONUtil.toList(picture.getTags(), String.class);
                for (String tag : tags) {
                    if (StrUtil.isNotBlank(tag)) {
                        tagCounts.merge(tag.trim(), 1, Integer::sum);
                    }
                }
            } catch (Exception ignored) {
                // 单个历史脏标签不阻断筛选选项聚合。
            }
        }
        List<String> categories = categoryCounts.entrySet().stream()
                .sorted((left, right) -> {
                    int countCompare = Integer.compare(right.getValue(), left.getValue());
                    return countCompare == 0 ? left.getKey().compareTo(right.getKey()) : countCompare;
                })
                .limit(12)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        List<String> tags = tagCounts.entrySet().stream()
                .sorted((left, right) -> {
                    int countCompare = Integer.compare(right.getValue(), left.getValue());
                    return countCompare == 0 ? left.getKey().compareTo(right.getKey()) : countCompare;
                })
                .limit(18)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
        PictureTagCategory result = new PictureTagCategory();
        result.setCategoryList(categories);
        result.setTagList(tags);
        return result;
    }
    /**
     * @description 对象转封装类, 只对单条数据进行脱敏
     * @author RQ
     * @date 2025/6/13 下午3:28
     */
    @Override
    public PictureVO getPictureVO(Picture picture, HttpServletRequest request) {
        PictureVO pictureVO = PictureVO.objToVo(picture);
        // 关联用户信息（通过图片实体的 userId 字段）
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = userService.getById(userId);
            ThrowUtils.throwIf(user == null, ErrorCode.OPERATION_ERROR, "关联用户不存在");
            pictureVO.setUser(userService.getUserVO(user));
        }

        return pictureVO;
    }

    /**
     * @description 分页对象转封装类
     * @author RQ
     * @date 2025/6/13 下午5:21
     */
    @Override
    public Page<PictureVO> getPictureVOPage(Page<Picture> picturePage) {
        List<Picture> pictureList = picturePage.getRecords();
        Page<PictureVO> pictureVOPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        if (CollUtil.isEmpty(pictureList)) {
            return pictureVOPage;
        }
        // 对象列表 => 封装对象列表
        List<PictureVO> pictureVOList = pictureList.stream().map(PictureVO::objToVo).collect(Collectors.toList());
        // 1. 关联查询用户信息
        Set<Long> userIdSet = pictureList.stream().map(Picture::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        pictureVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            pictureVO.setUser(userService.getUserVO(user));
        });
        pictureVOPage.setRecords(pictureVOList);
        return pictureVOPage;
    }

    /**
     * @description 图片审核
     * @author RQ
     * @date 2025/7/8 上午10:01
     */
    @Override
    public void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        Long id = pictureReviewRequest.getId();
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMS_ERROR, "图片ID为空");
        Integer reviewStatus = pictureReviewRequest.getReviewStatus();
        PictureReviewStatusEnum enumByValue = PictureReviewStatusEnum.getEnumByValue(reviewStatus);
        ThrowUtils.throwIf(enumByValue == null, ErrorCode.PARAMS_ERROR, "状态不存在");
        String reviewMessage = pictureReviewRequest.getReviewMessage();
        ThrowUtils.throwIf(StrUtil.isNotBlank(reviewMessage) && reviewMessage.length() > 512,
                ErrorCode.PARAMS_ERROR, "审核信息过长");
        ThrowUtils.throwIf(StrUtil.isBlank(reviewMessage), ErrorCode.PARAMS_ERROR, "审核信息不能为空");
        Picture oldpicture = this.getById(id);
        ThrowUtils.throwIf(oldpicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        ThrowUtils.throwIf(pictureReviewRequest.getSubmissionId() == null,
                ErrorCode.PARAMS_ERROR, "必须指定提交记录 ID");
        pictureSubmissionService.reviewSubmission(pictureReviewRequest, loginUser);
        invalidatePictureDetailCache(id);
        invalidatePictureListCache();
    }

    /**
     * @description 设置审核状态
     * @author RQ
     * @date 2025/7/9 下午2:03
     */
    @Override
    public void setPictureReviewStatus(Picture picture, User loginUser) {
        //管理员自动过审
        if (userService.isAdmin(loginUser)) {
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewMessage("管理员自动过审");
        } else {
            picture.setReviewStatus(PictureReviewStatusEnum.REVIEWING.getValue());

        }
    }

    /**
     * @return
     * @description 批量抓取图片
     * @author RQ
     * @date 2025/7/17 上午9:14
     */
    @Override
    public int doPictureBatchUpload(PictureByBatchRequest pictureByBatchRequest, User loginUser) {
        //判断数据是否存在
        String searchText = pictureByBatchRequest.getSearchText();
        Integer count = pictureByBatchRequest.getCount();
        String picName = pictureByBatchRequest.getPicName();
        // 名称前缀默认是searchText
        if (StrUtil.isBlank(picName)) {
            picName = searchText;
        }
        ThrowUtils.throwIf(StrUtil.isBlank(searchText), ErrorCode.PARAMS_ERROR, "搜索词不能为空");
        ThrowUtils.throwIf(count == null || count <= 0, ErrorCode.PARAMS_ERROR, "抓取数量不能为空");
        //抓取数量不能超过配置限制
        ThrowUtils.throwIf(count > tuyunProperties.getBatch().getMaxFetchCount(), ErrorCode.PARAMS_ERROR, "抓取数量超过配置限制");
        //构建url
        String fetchUrl = "https://cn.bing.com/images/async?q=" + searchText + "&mmasync=1";
        //进行链接
        Document document;
        try {
            document = Jsoup.connect(fetchUrl).get();
        } catch (IOException e) {
            log.error("抓取图片失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取页面失败");
        }
        // 定位包含图片的容器div（通过CSS选择器）
        Element div = document.getElementsByClass("dgControl").first();
        if (ObjUtil.isNull(div)) {  // 空指针防护
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取元素失败");
        }

        // 提取所有图片元素（选择class="mimg"的img标签）
        Elements imgElementList = div.select("img.mimg");
        if (CollUtil.isEmpty(imgElementList)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取元素失败");
        }

        // 遍历图片元素，提取图片URL
        List<String> imgUrlList = new ArrayList<>();
        int uploadCount = 0;
        for (Element imgElement : imgElementList) {
            String imgUrl = imgElement.attr("src");
            //判断url是否为空
            if (StrUtil.isBlank(imgUrl)) {
                log.info("图片url为空,已跳过:{}", imgUrl);
                continue;
            }
            imgUrlList.add(imgUrl);
            //清楚url参数
            imgUrl = imgUrl.split("\\?")[0];

            PictureUploadRequest pictureUploadRequest = new PictureUploadRequest();
            try {
                pictureUploadRequest.setPicName(picName + uploadCount + 1);
                PictureVO pictureVO = this.uploadPicture(imgUrl, pictureUploadRequest, loginUser);
                // 批量上传的图片直接发布（不需要草稿状态）
                this.lambdaUpdate().eq(Picture::getId, pictureVO.getId()).set(Picture::getIsDraft, 0).update();
                log.info("图片上传成功, id = {}", pictureVO.getId());
                uploadCount++;  // 成功计数
            } catch (Exception e) {
                log.error("图片上传失败", e);  // 捕获具体异常但不中断流程
                continue;
            }
            //判断是否上传成功
            if (uploadCount >= count) {
                break;
            }

        }
        // 打印所有图片URL
        for (String imgUrl : imgUrlList) {
            System.out.println(imgUrl);
        }


        return uploadCount;  // 返回实际成功数量

    }

    /**
     * @description 分页查询图片cache
     * @author RQ
     * @date 2025/7/19 下午5:28
     */
    @Override
    public Page<PictureVO> listPictureVOByPageWithCache(PictureQueryRequest pictureQueryRequest, HttpServletRequest request) {
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        // 限制爬虫
        ThrowUtils.throwIf(size > tuyunProperties.getBatch().getMaxPageSize(), ErrorCode.PARAMS_ERROR);
        User loginUser = null;
        try {
            loginUser = userService.getLoginUser(request);
        } catch (BusinessException ignored) {
            // 公共图库允许游客访问
        }
        Long spaceId = pictureQueryRequest.getSpaceId();
        if (spaceId == null) {
            pictureQueryRequest.setNullSpaceId(true);
            pictureQueryRequest.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            pictureQueryRequest.setIsDraft(0);
        } else {
            picturePermissionService.assertCanViewSpace(spaceId, loginUser);
        }

        // 构建缓存 key
        String listVersion = stringRedisTemplate.opsForValue().get(PICTURE_LIST_CACHE_VERSION_KEY);
        String accessScope = (spaceId == null ? "public" : "space:" + spaceId + ":user:" + loginUser.getId())
                + ":version:" + (listVersion == null ? "0" : listVersion);
        String queryCondition = accessScope + ":" + JSONUtil.toJsonStr(pictureQueryRequest);
        String hashKey = DigestUtils.md5DigestAsHex(queryCondition.getBytes());
        String cacheKey = "tuyun:listPictureVOByPage:" + hashKey;


        // 1.先从性能高的本地缓存中查询
        String cachedValue = localCacheManager.getIfPresent(cacheKey);
        if (cachedValue != null) {
            // 如果缓存命中，返回结果
            Page<PictureVO> cachedPage = JSONUtil.toBean(cachedValue, Page.class);
            return cachedPage;
        }

        // 2.再从 Redis 缓存中查询
        ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
        cachedValue = valueOps.get(cacheKey);
        if (cachedValue != null) {
            // 如果缓存命中,更新本地缓存
            localCacheManager.put(cacheKey, cachedValue);
            // 如果缓存命中,返回结果
            Page<PictureVO> redisPage = JSONUtil.toBean(cachedValue, Page.class);
            return redisPage;
        }
        log.info("缓存未命中，开始查询数据库，cacheKey={}", cacheKey);
        // 3.查询数据库
        Page<Picture> picturePage = this.page(new Page<>(current, size),
                this.getQueryWrapper(pictureQueryRequest));
        // 获取封装类
        Page<PictureVO> pictureVOPage = this.getPictureVOPage(picturePage);
        // 存入本地缓存
        String cacheValue = JSONUtil.toJsonStr(pictureVOPage);
        localCacheManager.put(cacheKey, cacheValue);
        // 存入 Redis 缓存
        // 5 - 10 分钟随机过期，防止雪崩
        int pageTtlMinSeconds = tuyunProperties.getCache().getPageTtlMinSeconds();
        int pageTtlMaxSeconds = Math.max(pageTtlMinSeconds + 1, tuyunProperties.getCache().getPageTtlMaxSeconds());
        int cacheExpireTime = pageTtlMinSeconds + RandomUtil.randomInt(0, pageTtlMaxSeconds - pageTtlMinSeconds);
        valueOps.set(cacheKey, cacheValue, cacheExpireTime, TimeUnit.SECONDS);

        // 返回结果
        return pictureVOPage;
    }

    /**
     * @description 检测空间权限
     * @author RQ
     * @date 2025/7/19 下午5:28
     */
    @Override
    public void checkSpaceAuth(Picture picture, User loginUser) {
        if (picture.getSpaceId() != null) {
            //判断用户是否是空间的管理员和创建人
            boolean isAdmin = userService.isAdmin(loginUser);
            if (!isAdmin && !picture.getUserId().equals(loginUser.getId())) {
                // 不是管理员和创建人不是空间管理员
                throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
            } else {
                //私有空间，仅空间管理员可操作
                if (!picture.getUserId().equals(loginUser.getId())) {
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
                }

            }

        }
    }

    /**
     * @description 删除图片
     * @author RQ
     * @date 2025/8/18 下午4:56
     */
    @Override
    public void deletePicture(Long pictureId, User loginUser) {
        // 1. 基础数据校验
        Picture oldPicture = this.getById(pictureId);
        //已经改为使用注解鉴权
//        checkSpaceAuth(oldPicture, loginUser); // 验证用户对图片所属空间的操作权限

        // 2. 事务操作（数据库删除 + 额度释放）
        transactionTemplate.execute(status -> {
            // 2.1 删除图片元数据
            boolean result = this.removeById(pictureId);
            ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);

            // 2.2 释放空间额度：减少空间已用容量和文件计数
            // 注意：额度更新需与删除操作原子化，避免数据不一致
            Long spaceId = oldPicture.getSpaceId();
            if (spaceId != null) {
                boolean update = spaceService.lambdaUpdate()
                        .eq(Space::getId, spaceId)
                        .setSql("totalSize = totalSize - " + oldPicture.getPicSize())
                        .setSql("totalCount = totalCount - 1")
                        .update();
                ThrowUtils.throwIf(!update, ErrorCode.OPERATION_ERROR, "额度更新失败");
            }
            return true; // 事务提交点
        });

        // 3. 异步清理文件（在事务提交后执行）
        // 说明：分离文件操作与数据库事务，避免分布式文件系统延迟影响事务性能
        fileManage.clearPictureFile(oldPicture);
        invalidatePictureDetailCache(pictureId);
        invalidatePictureListCache();
        pictureIndexSyncService.enqueueAfterCommit(pictureId, oldPicture.getRevision(),
                PictureIndexSyncService.allTargets());
    }

    /**
     * @description 根据 ID 查询图片，带穿透和击穿保护
     */
    @Override
    public Picture getPictureByIdWithCache(Long pictureId) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        // Bloom 未初始化完成时不能信任判断结果，否则可能把真实存在的图片误判为不存在
        boolean bloomReady = initPictureIdBloomFilterIfNecessary();
        if (bloomReady && !mightContainPictureId(pictureId)) {
            return null;
        }

        String cacheKey = buildPictureDetailCacheKey(pictureId);
        ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
        String cachedValue = valueOps.get(cacheKey);
        if (cachedValue != null) {
            return CACHE_NULL_VALUE.equals(cachedValue) ? null : JSONUtil.toBean(cachedValue, Picture.class);
        }

        // 缓存未命中时只允许一个请求回源数据库并重建缓存，避免热点 key 击穿数据库
        String lockKey = PICTURE_DETAIL_LOCK_KEY_PREFIX + pictureId;
        Boolean locked = valueOps.setIfAbsent(lockKey, "1", tuyunProperties.getCache().getDetailLockTtlSeconds(), TimeUnit.SECONDS);
        if (Boolean.TRUE.equals(locked)) {
            try {
                cachedValue = valueOps.get(cacheKey);
                if (cachedValue != null) {
                    return CACHE_NULL_VALUE.equals(cachedValue) ? null : JSONUtil.toBean(cachedValue, Picture.class);
                }
                Picture picture = this.getById(pictureId);
                if (picture == null) {
                    valueOps.set(cacheKey, CACHE_NULL_VALUE, tuyunProperties.getCache().getDetailNullTtlSeconds(), TimeUnit.SECONDS);
                    return null;
                }
                long cacheExpireTime = tuyunProperties.getCache().getDetailTtlSeconds() + RandomUtil.randomLong(0, tuyunProperties.getCache().getDetailTtlJitterSeconds());
                valueOps.set(cacheKey, JSONUtil.toJsonStr(picture), cacheExpireTime, TimeUnit.SECONDS);
                return picture;
            } finally {
                stringRedisTemplate.delete(lockKey);
            }
        }

        try {
            Thread.sleep(50);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "查询图片失败");
        }
        cachedValue = valueOps.get(cacheKey);
        if (cachedValue != null) {
            return CACHE_NULL_VALUE.equals(cachedValue) ? null : JSONUtil.toBean(cachedValue, Picture.class);
        }
        return this.getById(pictureId);
    }

    private String buildPictureDetailCacheKey(Long pictureId) {
        return PICTURE_DETAIL_CACHE_KEY_PREFIX + pictureId;
    }

    /**
     * 初始化 RedisBloom 图片 ID 过滤器，并用初始化锁避免多实例重复全量加载
     */
    private boolean initPictureIdBloomFilterIfNecessary() {
        try {
            if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(PICTURE_ID_BLOOM_FILTER_INIT_KEY))
                    && isPictureIdBloomFilterReady()) {
                return true;
            }

            ValueOperations<String, String> valueOps = stringRedisTemplate.opsForValue();
            Boolean locked = valueOps.setIfAbsent(PICTURE_ID_BLOOM_FILTER_INIT_LOCK_KEY, "1",
                    tuyunProperties.getCache().getBloomInitLockTtlSeconds(), TimeUnit.SECONDS);
            if (!Boolean.TRUE.equals(locked)) {
                return false;
            }
            try {
                if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(PICTURE_ID_BLOOM_FILTER_INIT_KEY))
                        && isPictureIdBloomFilterReady()) {
                    return true;
                }

                // 初始化标记和过滤器必须同时可信；任意一侧残留都视为不完整状态并重建
                if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(PICTURE_ID_BLOOM_FILTER_INIT_KEY))
                        || isPictureIdBloomFilterReady()) {
                    log.warn("检测到 RedisBloom 初始化状态不完整，清理后重新构建");
                    resetPictureIdBloomFilter();
                }

                if (!reservePictureIdBloomFilter()) {
                    resetPictureIdBloomFilter();
                    return false;
                }
                if (!isPictureIdBloomFilterReady()) {
                    log.warn("RedisBloom BF.RESERVE 后过滤器不可用，降级为直接查询数据库");
                    resetPictureIdBloomFilter();
                    return false;
                }

                List<Picture> pictureList = this.lambdaQuery().select(Picture::getId).list();
                for (Picture picture : pictureList) {
                    if (!addPictureIdToBloomFilter(picture.getId())) {
                        log.warn("RedisBloom 存量图片写入失败，清理不完整过滤器并降级");
                        resetPictureIdBloomFilter();
                        return false;
                    }
                }
                if (!isPictureIdBloomFilterReady()) {
                    log.warn("RedisBloom 存量图片写入完成后过滤器不可用，降级为直接查询数据库");
                    resetPictureIdBloomFilter();
                    return false;
                }

                // 只有过滤器和全部存量数据都可用时才写入初始化完成标记
                valueOps.set(PICTURE_ID_BLOOM_FILTER_INIT_KEY, "1");
                return true;
            } finally {
                stringRedisTemplate.delete(PICTURE_ID_BLOOM_FILTER_INIT_LOCK_KEY);
            }
        } catch (Exception e) {
            log.warn("RedisBloom 初始化失败，降级为直接查询数据库: {}", e.getMessage());
            resetPictureIdBloomFilter();
            return false;
        }
    }

    private boolean isPictureIdBloomFilterReady() {
        try {
            stringRedisTemplate.execute((RedisCallback<Object>) connection ->
                    connection.execute("BF.INFO", PICTURE_ID_BLOOM_FILTER_KEY.getBytes()));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean reservePictureIdBloomFilter() {
        try {
            stringRedisTemplate.execute((RedisCallback<Object>) connection -> {
                connection.execute("BF.RESERVE", PICTURE_ID_BLOOM_FILTER_KEY.getBytes(),
                        String.valueOf(tuyunProperties.getCache().getBloomErrorRate()).getBytes(),
                        String.valueOf(tuyunProperties.getCache().getBloomCapacity()).getBytes());
                return null;
            });
            return true;
        } catch (Exception e) {
            log.warn("RedisBloom BF.RESERVE 执行失败: {}", e.getMessage());
            return false;
        }
    }

    private void resetPictureIdBloomFilter() {
        try {
            stringRedisTemplate.delete(PICTURE_ID_BLOOM_FILTER_INIT_KEY);
        } catch (Exception e) {
            log.warn("删除 RedisBloom 初始化标记失败: {}", e.getMessage());
        }
        try {
            stringRedisTemplate.delete(PICTURE_ID_BLOOM_FILTER_KEY);
        } catch (Exception e) {
            log.warn("删除 RedisBloom 过滤器失败: {}", e.getMessage());
        }
    }

    private boolean mightContainPictureId(Long pictureId) {
        try {
            Object result = stringRedisTemplate.execute((RedisCallback<Object>) connection ->
                    connection.execute("BF.EXISTS", PICTURE_ID_BLOOM_FILTER_KEY.getBytes(), String.valueOf(pictureId).getBytes()));
            if (result == null) {
                log.warn("RedisBloom BF.EXISTS 未返回有效结果，降级为允许查询数据库");
                return true;
            }
            return isRedisTrue(result);
        } catch (Exception e) {
            log.warn("RedisBloom BF.EXISTS 执行失败，降级为允许查询数据库: {}", e.getMessage());
            return true;
        }
    }

    private boolean addPictureIdToBloomFilter(Long pictureId) {
        if (pictureId == null || pictureId <= 0) {
            return true;
        }
        try {
            stringRedisTemplate.execute((RedisCallback<Object>) connection ->
                    connection.execute("BF.ADD", PICTURE_ID_BLOOM_FILTER_KEY.getBytes(), String.valueOf(pictureId).getBytes()));
            Object result = stringRedisTemplate.execute((RedisCallback<Object>) connection ->
                    connection.execute("BF.EXISTS", PICTURE_ID_BLOOM_FILTER_KEY.getBytes(), String.valueOf(pictureId).getBytes()));
            return result != null && isRedisTrue(result);
        } catch (Exception e) {
            log.warn("RedisBloom BF.ADD 执行失败，跳过图片 ID 写入: {}", e.getMessage());
            return false;
        }
    }
    /**
     * 兼容不同 Redis 客户端对 BF.EXISTS 返回值的反序列化结果
     */
    private boolean isRedisTrue(Object result) {
        if (result == null) {
            return false;
        }
        if (result instanceof Boolean) {
            return Boolean.TRUE.equals(result);
        }
        if (result instanceof Number) {
            return ((Number) result).longValue() == 1L;
        }
        if (result instanceof byte[]) {
            return "1".equals(new String((byte[]) result));
        }
        return "1".equals(String.valueOf(result)) || "true".equalsIgnoreCase(String.valueOf(result));
    }

    @Override
    public void invalidatePictureDetailCache(Long pictureId) {
        if (pictureId != null && pictureId > 0) {
            stringRedisTemplate.delete(buildPictureDetailCacheKey(pictureId));
        }
    }

    @Override
    public void invalidatePictureListCache() {
        stringRedisTemplate.opsForValue().increment(PICTURE_LIST_CACHE_VERSION_KEY);
    }

    /**
     * @description 创建 AI 扩图任务
     * @author RQ
     * @date 2025/9/26 下午2:01
     */
    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        // 1. 获取图片 ID 并查询图片数据
        Long pictureId = createPictureOutPaintingTaskRequest.getPictureId();
        ThrowUtils.throwIf(pictureId == null, ErrorCode.PARAMS_ERROR, "图片 ID 不能为空");
        Picture picture = this.getPictureByIdWithCache(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在，ID: " + pictureId);
        //已经改为使用注解鉴权
        // 2. 权限校验
//        checkSpaceAuth(picture, loginUser);
        // 3. 构造 AI 扩图请求参数
        CreateOutPaintingTaskRequest outPaintingRequest = new CreateOutPaintingTaskRequest();
        CreateOutPaintingTaskRequest.Input input = new CreateOutPaintingTaskRequest.Input();
        input.setFunction("expand");
        input.setPrompt("请自然扩展图片边界，保持主体、构图和原有风格一致");
        input.setBaseImageUrl(picture.getUrl());
        outPaintingRequest.setInput(input);
        if (createPictureOutPaintingTaskRequest.getParameters() != null) {
            outPaintingRequest.setParameters(createPictureOutPaintingTaskRequest.getParameters());
        }
        // 4. 调用 AI 服务创建扩图任务
        return aliYunAiApi.createOutPaintingTask(outPaintingRequest);
    }

}




