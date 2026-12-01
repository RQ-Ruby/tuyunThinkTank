package com.RQ.tuyunthinktank.manage.upload;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.RQ.tuyunthinktank.config.CosClientConfig;
import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.manage.SaveManage;
import com.RQ.tuyunthinktank.model.dto.file.UploadPictureResult;
import com.qcloud.cos.model.PutObjectResult;
import com.qcloud.cos.model.ciModel.persistence.CIUploadResult;
import com.qcloud.cos.model.ciModel.persistence.CIObject;
import com.qcloud.cos.model.ciModel.persistence.ImageInfo;
import com.qcloud.cos.model.ciModel.persistence.ProcessResults;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;

import javax.annotation.Resource;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 图片上传模板类（使用模板方法模式）
 * 定义标准化的图片上传流程，具体实现由子类完成：
 * 1. 支持本地文件/网络图片等不同来源
 * 2. 自动生成唯一文件名
 * 3. 上传到对象存储
 * 4. 返回标准化结果
 *
 * @className: PictureUploadTemplate
 * @author/date: RQ/2025/07/16
 */
@Slf4j
public abstract class PictureUploadTemplate {

    private static final Tika TIKA = new Tika();

    private static final Pattern INVALID_FILE_NAME_CHARS = Pattern.compile("[<>:\"/\\\\|?*]");

    @Resource
    protected SaveManage cosManager;  // 对象存储管理组件

    @Resource
    protected CosClientConfig cosClientConfig;  // COS客户端配置

    @Resource
    protected TuyunProperties properties;

    @Resource
    protected LocalPictureStorage localPictureStorage;

    /**
     * 模板方法：定义标准上传流程（不可重写）
     *
     * @param inputSource 图片来源（由子类定义具体类型）
     * @param uploadPathPrefix 存储路径前缀（如：avatar/）
     * @return 标准化的上传结果
     * @throws BusinessException 上传失败时抛出业务异常
     */
    public final UploadPictureResult uploadPicture(Object inputSource, String uploadPathPrefix) {
        // 校验图片有效性（抽象方法）
        validPicture(inputSource);

        String originFilename = sanitizeFilename(getOriginFilename(inputSource));
        String originalExtension = normalizeExtension(FileUtil.getSuffix(originFilename));
        File tempFile = null;
        String uploadPath = null;
        try {
            // 创建与业务目录解耦的系统临时文件，避免把存储路径作为文件名前缀
            tempFile = File.createTempFile("tuyun-picture-", ".upload");

            // 处理输入源并写入临时文件（抽象方法）
            processFile(inputSource, tempFile);

            // 真实内容类型在下载或落盘完成后统一校验，URL 下载同样经过该流程
            String detectedExtension = detectPictureExtension(tempFile, originalExtension);
            String uploadFilename = String.format("%s_%s.%s",
                    DateUtil.formatDate(new Date()),
                    RandomUtil.randomString(16),
                    detectedExtension);
            uploadPath = String.format("/%s/%s", uploadPathPrefix, uploadFilename);

            try {
                CIUploadResult ciUploadResult;
                if (tempFile.length() > cosClientConfig.getMultipartUploadThreshold()) {
                    cosManager.putObjectByTransferManager(uploadPath, tempFile);
                    ciUploadResult = cosManager.processUploadedPicture(uploadPath, tempFile);
                } else {
                    PutObjectResult putObjectResult = cosManager.putPicture(uploadPath, tempFile);
                    ciUploadResult = putObjectResult.getCiUploadResult();
                }
                ImageInfo imageInfo = ciUploadResult.getOriginalInfo().getImageInfo();
                // 获得处理后的图片信息
                ProcessResults processResults = ciUploadResult.getProcessResults();
                List<CIObject> objectList = processResults.getObjectList();
                if (CollUtil.isNotEmpty(objectList)) {
                    CIObject compressedCiObject = objectList.get(0);
                    CIObject thumbnailCiObject = compressedCiObject;
                    if (objectList.size() > 1) {
                        thumbnailCiObject = objectList.get(1);
                    }
                    return buildResult(originFilename, compressedCiObject, thumbnailCiObject);
                }

                // 构建标准化返回结果
                return buildResult(originFilename, tempFile, uploadPath, imageInfo);
            } catch (Exception cosError) {
                if (!properties.getUpload().isLocalFallbackEnabled()) {
                    throw cosError;
                }
                log.warn("COS 图片上传不可用，切换本地文件回退，filename={}，error={}",
                        originFilename, cosError.getMessage());
                return localPictureStorage.store(originFilename, tempFile, detectedExtension);
            }
        } catch (BusinessException e) {
            log.warn("图片上传校验失败 | filename={} | path={} | error={}",
                    originFilename, uploadPath, e.getMessage());
            throw e;
        } catch (Exception e) {
            log.error("图片上传失败 | path={}", uploadPath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片上传失败，请检查文件后重试");
        } finally {
            // 清理临时文件（确保资源释放）
            deleteTempFile(tempFile);
        }
    }

    /**
     * 过滤文件名中的非法字符
     *
     * @param filename 原始文件名
     * @return 过滤后的文件名
     */
    private String sanitizeFilename(String filename) {
        String safeFilename = INVALID_FILE_NAME_CHARS.matcher(StrUtil.blankToDefault(filename, "image"))
                .replaceAll("");
        return StrUtil.isBlank(safeFilename) ? "image" : safeFilename;
    }

    /**
     * 按文件内容识别真实图片类型，并校验原始扩展名是否与真实类型一致
     */
    String detectPictureExtension(File tempFile, String originalExtension) throws Exception {
        String mediaType;
        try (InputStream inputStream = new BufferedInputStream(Files.newInputStream(tempFile.toPath()))) {
            mediaType = TIKA.detect(inputStream);
        }
        mediaType = StrUtil.blankToDefault(mediaType, "application/octet-stream")
                .split(";", 2)[0]
                .trim()
                .toLowerCase(Locale.ROOT);

        String detectedExtension = resolvePictureExtension(mediaType);
        if (detectedExtension == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,
                    "文件真实类型不是受支持的图片：" + mediaType);
        }
        if (StrUtil.isNotBlank(originalExtension) && !originalExtension.equals(detectedExtension)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR,
                    "图片扩展名与实际内容不一致，扩展名=" + originalExtension
                            + "，真实类型=" + mediaType);
        }
        return detectedExtension;
    }

    private String resolvePictureExtension(String mediaType) {
        if ("image/jpeg".equals(mediaType)
                || "image/jpg".equals(mediaType)
                || "image/pjpeg".equals(mediaType)) {
            return "jpg";
        }
        if ("image/png".equals(mediaType)) {
            return "png";
        }
        if ("image/webp".equals(mediaType) || "image/x-webp".equals(mediaType)) {
            return "webp";
        }
        return null;
    }

    private String normalizeExtension(String extension) {
        String normalized = StrUtil.blankToDefault(extension, "").toLowerCase(Locale.ROOT);
        if ("jpeg".equals(normalized)) {
            return "jpg";
        }
        return normalized;
    }

    /**
     * 校验图片有效性（抽象方法）
     * 子类需实现具体校验逻辑：格式、大小、内容等
     *
     * @param inputSource 图片来源
     * @throws BusinessException 校验失败时抛出异常
     */
    protected abstract void validPicture(Object inputSource);

    /**
     * 获取原始文件名（抽象方法）
     * 子类需实现具体校验逻辑：格式、大小、内容等
     *
     * @param inputSource 图片来源
     * @return 原始文件名（含后缀）
     */
    protected abstract String getOriginFilename(Object inputSource);

    /**
     * 处理输入源→写入临时文件（抽象方法）
     * 子类需实现具体转换逻辑：下载网络图片/复制本地文件等
     *
     * @param inputSource 图片来源
     * @param tempFile    目标临时文件
     * @throws Exception 处理失败时抛出异常
     */
    protected abstract void processFile(Object inputSource, File tempFile) throws Exception;

    private UploadPictureResult buildResult(String originFilename, CIObject compressedCiObject,
                                            CIObject thumbnailCiObject) {
        UploadPictureResult result = new UploadPictureResult();
        // 提取图片元信息
        int width = compressedCiObject.getWidth();
        int height = compressedCiObject.getHeight();
        double scale = NumberUtil.round(width * 1.0 / height, 2).doubleValue();

        // 封装返回数据
        result.setPicName(FileUtil.mainName(originFilename));  // 不含后缀的文件名
        result.setPicWidth(width);
        result.setPicHeight(height);
        result.setPicScale(scale);
        result.setPicFormat(compressedCiObject.getFormat());
        result.setPicSize(Long.valueOf(compressedCiObject.getSize()));
        result.setUrl(cosClientConfig.getHost() + "/" + compressedCiObject.getKey());  // 完整访问URL
        // 封装缩略图地址
        result.setThumbnailUrl(cosClientConfig.getHost() + "/" + thumbnailCiObject.getKey());
        return result;
    }

    /**
     * 构建标准化返回结果
     *
     * @param originFilename 原始文件名
     * @param file           临时文件对象
     * @param uploadPath     存储路径
     * @param imageInfo      图片元信息
     * @return 标准化的上传结果
     */
    private UploadPictureResult buildResult(String originFilename, File file,
                                            String uploadPath, ImageInfo imageInfo) {
        UploadPictureResult result = new UploadPictureResult();
        // 提取图片元信息
        int width = imageInfo.getWidth();
        int height = imageInfo.getHeight();
        double scale = NumberUtil.round(width * 1.0 / height, 2).doubleValue();

        // 封装返回数据
        result.setPicName(FileUtil.mainName(originFilename));  // 不含后缀的文件名
        result.setPicWidth(width);
        result.setPicHeight(height);
        result.setPicScale(scale);
        result.setPicFormat(imageInfo.getFormat());
        result.setPicSize(FileUtil.size(file));
        result.setUrl(cosClientConfig.getHost() + "/" + uploadPath);  // 完整访问URL

        return result;
    }

    /**
     * 清理临时文件
     *
     * @param file 待删除的临时文件
     */
    public void deleteTempFile(File file) {
        if (file == null) {
            return;
        }

        if (!file.delete()) {  // 删除失败时记录告警
            log.warn("临时文件删除失败 | path={}", file.getAbsolutePath());
        }
    }
}
