package com.RQ.tuyunthinktank.review.api.controller;

import com.RQ.tuyunthinktank.annotation.AuthCheck;
import com.RQ.tuyunthinktank.common.BaseResponse;
import com.RQ.tuyunthinktank.common.ResultUtils;
import com.RQ.tuyunthinktank.constant.UserConstant;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewSummaryVO;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewTodoPageVO;
import com.RQ.tuyunthinktank.review.api.dto.PictureReviewWorkflowVO;
import com.RQ.tuyunthinktank.review.application.service.PictureReviewWorkflowCoordinator;
import com.RQ.tuyunthinktank.review.application.service.PictureReviewWorkflowQueryService;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;

@RestController
@RequestMapping("/review/workflow")
@RequiredArgsConstructor
public class PictureReviewWorkflowController {

    private final PictureService pictureService;
    private final PicturePermissionService picturePermissionService;
    private final UserService userService;
    private final PictureReviewWorkflowCoordinator workflowCoordinator;
    private final PictureReviewWorkflowQueryService workflowQueryService;

    @GetMapping("/picture/{pictureId}")
    public BaseResponse<PictureReviewWorkflowVO> getPictureWorkflow(@PathVariable Long pictureId,
                                                                   HttpServletRequest request) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        User loginUser = userService.getLoginUser(request);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        boolean admin = userService.isAdmin(loginUser);
        ThrowUtils.throwIf(!admin && !picturePermissionService.canEdit(picture, loginUser),
                ErrorCode.NO_AUTH_ERROR, "没有查看审批流程的权限");
        return ResultUtils.success(workflowQueryService.getDetail(pictureId, admin));
    }

    @GetMapping("/id/{workflowId}")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<PictureReviewWorkflowVO> getWorkflowById(@PathVariable Long workflowId) {
        ThrowUtils.throwIf(workflowId == null || workflowId <= 0, ErrorCode.PARAMS_ERROR, "申请编号非法");
        PictureReviewWorkflowVO workflow = workflowQueryService.getDetailByWorkflowId(workflowId, true);
        ThrowUtils.throwIf(workflow == null, ErrorCode.NOT_FOUND_ERROR, "审批流程不存在");
        return ResultUtils.success(workflow);
    }

    @PostMapping("/picture/{pictureId}/sync")
    public BaseResponse<PictureReviewWorkflowVO> syncPictureWorkflow(@PathVariable Long pictureId,
                                                                    HttpServletRequest request) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR, "图片 ID 非法");
        User loginUser = userService.getLoginUser(request);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        boolean admin = userService.isAdmin(loginUser);
        ThrowUtils.throwIf(!admin && !picturePermissionService.canEdit(picture, loginUser),
                ErrorCode.NO_AUTH_ERROR, "没有同步审批流程的权限");
        workflowCoordinator.synchronize(pictureId);
        return ResultUtils.success(workflowQueryService.getDetail(pictureId, admin));
    }

    @GetMapping("/todo")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<PictureReviewTodoPageVO> listTodo(@RequestParam(defaultValue = "1") long current,
                                                          @RequestParam(defaultValue = "10") long pageSize) {
        ThrowUtils.throwIf(current <= 0 || pageSize <= 0 || pageSize > 20,
                ErrorCode.PARAMS_ERROR, "分页参数非法");
        return ResultUtils.success(workflowQueryService.listTodo(current, pageSize));
    }

    @GetMapping("/summary")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<PictureReviewSummaryVO> summary() {
        return ResultUtils.success(workflowQueryService.summary());
    }
}
