package com.rq.tuyunthinktank.service;

import com.rq.tuyunthinktank.model.dto.space.SpaceAddRequest;
import com.rq.tuyunthinktank.model.dto.space.SpaceQueryRequest;
import com.rq.tuyunthinktank.model.entity.Space;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.vo.SpaceVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;

import javax.servlet.http.HttpServletRequest;

/**
 * 针对表【space(空间)】的数据库操作Service
 */
public interface SpaceService extends IService<Space> {

    /**
     * 添加空间
     */
    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);

    /**
     * 删除空间及其全部图片资源
     *
     * @param spaceId   空间 ID
     * @param loginUser 当前登录用户
     */
    void deleteSpace(Long spaceId, User loginUser);

    /**
     * 校验
     *
     * @param space
     * @param add
     */
    public void validSpace(Space space, boolean add);

    /**
     * 获取空间VO
     */
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request);

    /**
     * 分页对象转为VO
     */
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request);

    /**
     * 获取查询条件
     */
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    /**
     * 填充空间信息
     */
    public void fillSpaceBySpace(Space space);
}
