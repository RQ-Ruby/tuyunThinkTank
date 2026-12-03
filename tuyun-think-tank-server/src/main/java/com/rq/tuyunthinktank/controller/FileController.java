package com.rq.tuyunthinktank.controller;

import com.rq.tuyunthinktank.annotation.AuthCheck;
import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.common.ResultUtils;
import com.rq.tuyunthinktank.constant.UserConstant;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.exception.ThrowUtils;
import com.rq.tuyunthinktank.manage.upload.CosObjectStorage;
import com.rq.tuyunthinktank.manage.upload.FilePictureUpload;
import com.rq.tuyunthinktank.model.dto.file.UploadPictureResult;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.io.File;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/file")
@Slf4j
public class FileController {
    private static final Set<String> IMAGE_FOLDERS = Set.of("avatar", "space-cover");

    @Resource
    private CosObjectStorage cosObjectStorage;
    @Resource
    private FilePictureUpload filePictureUpload;
    @Resource
    private UserService userService;

    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    @PostMapping("/test/upload")
    public BaseResponse<String> testUploadFile(@RequestPart("file") MultipartFile multipartFile) {
        String filename = multipartFile.getOriginalFilename();
        String filepath = String.format("/test/%s", filename);
        File file = null;
        try {
            file = File.createTempFile(filepath, null);
            multipartFile.transferTo(file);
            cosObjectStorage.putObject(filepath, file);
            return ResultUtils.success(filepath);
        } catch (Exception e) {
            log.error("file upload error, filepath = " + filepath, e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "上传失败");
        } finally {
            if (file != null) {
                boolean delete = file.delete();
                if (!delete) {
                    log.error("file delete error, filepath = {}", filepath);
                }
            }
        }
    }

    /**
     * 上传头像或空间封面。登录用户均可上传，具体资料修改仍由用户接口做权限校验。
     */
    @AuthCheck
    @PostMapping("/image/upload")
    public BaseResponse<String> uploadImage(@RequestPart("file") MultipartFile file,
                                             @RequestParam(defaultValue = "avatar") String folder,
                                             HttpServletRequest request) {
        ThrowUtils.throwIf(file == null || file.isEmpty(), ErrorCode.PARAMS_ERROR, "请选择图片文件");
        String normalizedFolder = folder == null ? "" : folder.trim().toLowerCase(Locale.ROOT);
        ThrowUtils.throwIf(!IMAGE_FOLDERS.contains(normalizedFolder), ErrorCode.PARAMS_ERROR, "图片用途不支持");
        User loginUser = userService.getLoginUser(request);
        UploadPictureResult result = filePictureUpload.uploadPicture(file,
                normalizedFolder + "/" + loginUser.getId());
        return ResultUtils.success(result.getUrl());
    }
}
