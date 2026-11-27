package com.RQ.tuyunthinktank.graph;

import com.RQ.tuyunthinktank.annotation.AuthCheck;
import com.RQ.tuyunthinktank.common.BaseResponse;
import com.RQ.tuyunthinktank.common.ResultUtils;
import com.RQ.tuyunthinktank.constant.UserConstant;
import com.RQ.tuyunthinktank.exception.ErrorCode;
import com.RQ.tuyunthinktank.exception.ThrowUtils;
import com.RQ.tuyunthinktank.graph.dto.GraphAdminBatchRequest;
import com.RQ.tuyunthinktank.graph.dto.GraphAdminListRequest;
import com.RQ.tuyunthinktank.graph.dto.GraphRetryRequest;
import com.RQ.tuyunthinktank.graph.vo.GraphRetryResultVO;
import com.RQ.tuyunthinktank.graph.vo.GraphSyncStatusVO;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 * description: 四期图谱管理页兼容接口
 *
 * @author richdu
 * @date 2026/11/27 17:10
 */
@RestController
@RequestMapping("/admin/graph")
public class PictureGraphAdminController {

    /**
     * 图谱服务
     */
    @Resource
    private PictureGraphService pictureGraphService;

    /**
     * name: 图谱同步列表
     * description: 按状态、空间和图片名称或 ID 查询同步记录
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param request 列表请求
     * @return {@link BaseResponse<Page<GraphSyncStatusVO>>}
     */
    @PostMapping("/list")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<GraphSyncStatusVO>> list(@RequestBody GraphAdminListRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "查询条件不能为空");
        return ResultUtils.success(pictureGraphService.listSyncStatus(request.getStatus(), request.getSpaceId(),
                request.getSearchText(), request.getCurrent(), request.getPageSize()));
    }

    /**
     * name: 批量同步图谱
     * description: 管理页按图片 ID 立即重试图谱同步，未指定图片时可执行补齐
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param request 批量同步请求
     * @return {@link BaseResponse<Boolean>}
     */
    @PostMapping("/sync")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> sync(@RequestBody GraphAdminBatchRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR, "同步条件不能为空");
        List<Long> pictureIds = new ArrayList<>();
        if (request.getPictureId() != null) {
            pictureIds.add(request.getPictureId());
        }
        if (request.getPictureIds() != null) {
            pictureIds.addAll(request.getPictureIds());
        }
        if (pictureIds.isEmpty()) {
            ThrowUtils.throwIf(!Boolean.TRUE.equals(request.getForce()), ErrorCode.PARAMS_ERROR,
                    "请指定图片 ID 或选择强制补齐");
            GraphRetryResultVO result = pictureGraphService.rebuildPublished(5000);
            return ResultUtils.success(result.getFailedCount() == 0);
        }
        GraphRetryRequest retryRequest = new GraphRetryRequest();
        retryRequest.setPictureIds(pictureIds);
        retryRequest.setRetryFailed(false);
        GraphRetryResultVO result = pictureGraphService.retry(retryRequest);
        return ResultUtils.success(result.getFailedCount() == 0);
    }

    /**
     * name: 补齐已发布图片图谱
     * description: 按固定上限同步当前所有已发布图片
     *
     * @author richdu
     * @date 2026/11/27 17:10
     * @param request 兼容前端强制重建参数
     * @return {@link BaseResponse<Boolean>}
     */
    @PostMapping("/rebuild")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> rebuild(@RequestBody(required = false) GraphAdminBatchRequest request) {
        GraphRetryResultVO result = pictureGraphService.rebuildPublished(5000);
        return ResultUtils.success(result.getFailedCount() == 0);
    }
}
