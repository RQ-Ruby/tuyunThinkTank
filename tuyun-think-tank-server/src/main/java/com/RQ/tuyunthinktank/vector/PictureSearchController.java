package com.RQ.tuyunthinktank.vector;

import com.RQ.tuyunthinktank.common.BaseResponse;
import com.RQ.tuyunthinktank.common.ResultUtils;
import com.RQ.tuyunthinktank.exception.BusinessException;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.service.UserService;
import com.RQ.tuyunthinktank.vector.ai.PictureAiSearchService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

/**
 * 三期图片搜索接口。
 */
@RestController
@RequestMapping("/search")
public class PictureSearchController {

    @Resource
    private PictureSearchService pictureSearchService;

    @Resource
    private UserService userService;

    @Resource
    private PictureAiSearchService pictureAiSearchService;

    /**
     * 关键词搜索。
     *
     * @param request       请求
     * @param httpRequest   HTTP 请求
     * @return 图片匹配结果
     */
    @PostMapping("/keyword")
    public BaseResponse<Page<PictureMatchVO>> keyword(@RequestBody KeywordSearchRequest request,
                                                       HttpServletRequest httpRequest) {
        User loginUser = getLoginUserOrNull(httpRequest);
        return ResultUtils.success(pictureSearchService.keywordSearch(request, loginUser));
    }

    /**
     * 画面描述语义搜索。
     *
     * @param request       请求
     * @param httpRequest   HTTP 请求
     * @return 图片匹配结果
     */
    @PostMapping("/semantic")
    public BaseResponse<Page<PictureMatchVO>> semantic(@RequestBody SemanticSearchRequest request,
                                                        HttpServletRequest httpRequest) {
        User loginUser = getLoginUserOrNull(httpRequest);
        if (request != null && Boolean.TRUE.equals(request.getAiEnabled())) {
            return ResultUtils.success(pictureAiSearchService.search(request, loginUser));
        }
        return ResultUtils.success(pictureSearchService.semanticSearch(request, loginUser));
    }

    /**
     * 上传临时参考图做相似图搜索。
     *
     * @param file          参考图
     * @param spaceId       可选空间 ID
     * @param current       当前页
     * @param pageSize      每页数量
     * @param httpRequest   HTTP 请求
     * @return 图片匹配结果
     */
    @PostMapping(value = "/similar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BaseResponse<Page<PictureMatchVO>> similar(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "spaceId", required = false) Long spaceId,
            @RequestParam(value = "current", defaultValue = "1") int current,
            @RequestParam(value = "pageSize", defaultValue = "10") int pageSize,
            HttpServletRequest httpRequest) {
        User loginUser = getLoginUserOrNull(httpRequest);
        return ResultUtils.success(pictureSearchService.similarByFile(
                file, spaceId, current, pageSize, loginUser));
    }

    /**
     * 以已有图片 ID 做相似图搜索。
     *
     * @param request       请求
     * @param httpRequest   HTTP 请求
     * @return 图片匹配结果
     */
    @PostMapping("/similar/by-id")
    public BaseResponse<Page<PictureMatchVO>> similarById(@RequestBody SimilarSearchRequest request,
                                                           HttpServletRequest httpRequest) {
        User loginUser = getLoginUserOrNull(httpRequest);
        return ResultUtils.success(pictureSearchService.similarByPicture(request, loginUser));
    }

    /**
     * 游客访问公共图库时允许没有登录态，后续权限服务会继续校验。
     */
    private User getLoginUserOrNull(HttpServletRequest request) {
        try {
            return userService.getLoginUser(request);
        } catch (BusinessException ignored) {
            return null;
        }
    }
}
