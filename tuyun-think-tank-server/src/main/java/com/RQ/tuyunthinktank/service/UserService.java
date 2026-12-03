package com.RQ.tuyunthinktank.service;

import com.RQ.tuyunthinktank.model.dto.user.UserQueryRequest;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.vo.LoginUserVO;
import com.RQ.tuyunthinktank.model.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;

import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 针对表【user(用户)】的数据库操作Service
 */
public interface UserService extends IService<User> {

    /**
     * @param userAccount   用户账号
     * @param userPassword  用户密码
     * @param checkPassword 校验密码
     * 用户注册
     * @return: long
     */
    long userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 密码加密
     * @return: java.lang.String
     */
    String getEncryptPassword(String userPassword);

    /**
     * 用户登录
     */
    LoginUserVO userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /**
     * 将用户信息封装为 LoginUserVO(脱敏)
     * @return: com.RQ.tuyunthinktank.model.vo.LoginUserVO
     */
    LoginUserVO getLoginUserVO(User user);

    /**
     * 将用户信息封装为 UserVO (脱敏)
     * @return: com.RQ.tuyunthinktank.model.vo.UserVO
     */
    UserVO getUserVO(User user);

    /**
     * 将用户信息封装为 UserVO<List>列表 (脱敏)
     * @return: java.util.List<com.RQ.tuyunthinktank.model.vo.UserVO>
     */
    List<UserVO> getUserVOList(List<User> user);

    /**
     * @param request
     * 获取当前登录用户
     * @return: com.RQ.tuyunthinktank.model.entity.User
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 分页查询
     * @return: com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<com.RQ.tuyunthinktank.model.entity.User>
     */
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);

    /**
     * 用户注销(退出登录)
     * @return: boolean
     */
    boolean userLogout(HttpServletRequest request);

    /**
     * 判断是否为管理员
     * @return: boolean
     */
    boolean isAdmin(User user);

    /**
     * 判断用户是否为空间创建者或管理员
     * @return: boolean
     */
    boolean isSpaceCreatorOrAdmin(Long spaceId, User loginUser);
}
