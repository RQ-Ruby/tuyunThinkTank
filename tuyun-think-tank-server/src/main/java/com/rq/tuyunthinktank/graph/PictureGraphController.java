package com.rq.tuyunthinktank.graph;

import com.rq.tuyunthinktank.annotation.AuthCheck;
import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.common.ResultUtils;
import com.rq.tuyunthinktank.constant.UserConstant;
import com.rq.tuyunthinktank.graph.dto.GraphExploreRequest;
import com.rq.tuyunthinktank.graph.dto.GraphRetryRequest;
import com.rq.tuyunthinktank.graph.dto.GraphSearchRequest;
import com.rq.tuyunthinktank.graph.vo.GraphExploreVO;
import com.rq.tuyunthinktank.graph.vo.GraphRecommendationVO;
import com.rq.tuyunthinktank.graph.vo.GraphRetryResultVO;
import com.rq.tuyunthinktank.graph.vo.GraphSearchResultVO;
import com.rq.tuyunthinktank.graph.vo.GraphSyncStatusVO;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.manage.auth.LoginUserResolver;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * description: 四期图片知识图谱查询与管理接口
 *
 */
@RestController
@RequestMapping("/graph")
public class PictureGraphController {

    /**
     * 图谱服务
     */
    @Resource
    private PictureGraphService pictureGraphService;

    /**
     * 用户服务
     */
    @Resource
    private LoginUserResolver loginUserResolver;

    /**
     * name: 主题相关推荐
     * description: 根据共同标签和分类返回当前账号可见的相关图片
     *
     * @param pictureId 源图片 ID
     * @param limit 返回数量
     * @param request HTTP 请求
     * @return {@link BaseResponse<GraphRecommendationVO>}
     */
    @GetMapping("/recommend")
    public BaseResponse<GraphRecommendationVO> recommend(@RequestParam Long pictureId,
                                                         @RequestParam(defaultValue = "8") int limit,
                                                         HttpServletRequest request) {
        User loginUser = loginUserResolver.resolveOrNull(request);
        return ResultUtils.success(pictureGraphService.recommend(pictureId, limit, loginUser));
    }

    /**
     * name: 标签和分类探索
     * description: 按标签、分类、画幅和空间连续筛选可见图片，并返回关联标签计数
     *
     * @param exploreRequest 探索条件
     * @param request HTTP 请求
     * @return {@link BaseResponse<GraphExploreVO>}
     */
    @PostMapping("/explore")
    public BaseResponse<GraphExploreVO> explore(@RequestBody GraphExploreRequest exploreRequest,
                                                HttpServletRequest request) {
        User loginUser = loginUserResolver.resolveOrNull(request);
        return ResultUtils.success(pictureGraphService.explore(exploreRequest, loginUser));
    }

    /**
     * name: 图属性检索
     * description: 为后续 Agent 工具提供按标签、分类、画幅和空间检索图片的接口
     *
     * @param searchRequest 检索条件
     * @param request HTTP 请求
     * @return {@link BaseResponse<GraphSearchResultVO>}
     */
    @PostMapping("/search")
    public BaseResponse<GraphSearchResultVO> search(@RequestBody GraphSearchRequest searchRequest,
                                                    HttpServletRequest request) {
        User loginUser = loginUserResolver.resolveOrNull(request);
        return ResultUtils.success(pictureGraphService.searchByAttributes(searchRequest, loginUser));
    }

    /**
     * name: 查询图谱同步状态
     * description: 管理员按状态和空间筛选图片图谱同步情况
     *
     * @param status 同步状态
     * @param spaceId 空间 ID
     * @param current 当前页
     * @param pageSize 每页数量
     * @return {@link BaseResponse<Page<GraphSyncStatusVO>>}
     */
    @GetMapping("/admin/sync-status")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<GraphSyncStatusVO>> listSyncStatus(@RequestParam(required = false) String status,
                                                                @RequestParam(required = false) Long spaceId,
                                                                @RequestParam(defaultValue = "1") long current,
                                                                @RequestParam(defaultValue = "20") int pageSize) {
        return ResultUtils.success(pictureGraphService.listSyncStatus(status, spaceId, current, pageSize));
    }

    /**
     * name: 重试图谱同步
     * description: 管理员按图片 ID 重试，或批量重试失败任务
     *
     * @param retryRequest 重试条件
     * @return {@link BaseResponse<GraphRetryResultVO>}
     */
    @PostMapping("/admin/retry")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<GraphRetryResultVO> retry(@RequestBody GraphRetryRequest retryRequest) {
        return ResultUtils.success(pictureGraphService.retry(retryRequest));
    }
}
