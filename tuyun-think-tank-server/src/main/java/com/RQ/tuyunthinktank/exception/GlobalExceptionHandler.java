package com.RQ.tuyunthinktank.exception;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.exception.NotPermissionException;
import com.RQ.tuyunthinktank.common.BaseResponse;
import com.RQ.tuyunthinktank.common.ResultUtils;
import com.RQ.tuyunthinktank.graph.PictureGraphException;
import com.RQ.tuyunthinktank.review.infrastructure.client.FlowableRestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * @description 全局异常处理器
 * @author RQ
 * @date 2025/5/25 下午4:27
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(NotLoginException.class)
    public BaseResponse<?> notLoginException(NotLoginException e) {
        log.error("NotLoginException", e);
        return ResultUtils.error(ErrorCode.NOT_LOGIN_ERROR, e.getMessage());
    }

    @ExceptionHandler(NotPermissionException.class)
    public BaseResponse<?> notPermissionExceptionHandler(NotPermissionException e) {
        log.error("NotPermissionException", e);
        return ResultUtils.error(ErrorCode.NO_AUTH_ERROR, e.getMessage());
    }


    @ExceptionHandler(BusinessException.class)
    public BaseResponse<?> businessExceptionHandler(BusinessException e) {
        log.error("BusinessException", e);
        return ResultUtils.error(e.getCode(), e.getMessage());
    }

    @ExceptionHandler({MaxUploadSizeExceededException.class, MultipartException.class, MissingServletRequestPartException.class})
    public BaseResponse<?> uploadExceptionHandler(Exception e) {
        log.warn("图片上传请求不完整或超过大小限制: {}", e.getMessage());
        return ResultUtils.error(ErrorCode.PARAMS_ERROR, "上传文件不完整或超过 20MB 限制");
    }

    @ExceptionHandler(FlowableRestException.class)
    public BaseResponse<?> flowableExceptionHandler(FlowableRestException e) {
        log.warn("Flowable 审批流程操作失败: {}", e.getMessage());
        return ResultUtils.error(ErrorCode.OPERATION_ERROR, e.getMessage());
    }

    @ExceptionHandler(PictureGraphException.class)
    public BaseResponse<?> pictureGraphExceptionHandler(PictureGraphException e) {
        log.warn("图片图谱操作失败: {}", e.getMessage());
        return ResultUtils.error(ErrorCode.OPERATION_ERROR, e.getMessage());
    }
    @ExceptionHandler(RuntimeException.class)
    public BaseResponse<?> runtimeExceptionHandler(RuntimeException e) {
        log.error("RuntimeException", e);
        return ResultUtils.error(ErrorCode.SYSTEM_ERROR, "系统错误");
    }
}

