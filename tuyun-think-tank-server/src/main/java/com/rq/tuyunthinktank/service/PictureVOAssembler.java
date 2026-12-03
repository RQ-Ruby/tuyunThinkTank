package com.rq.tuyunthinktank.service;

import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.exception.ThrowUtils;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** 批量组装 PictureVO，避免逐图查询关联用户。 */
@Component
public class PictureVOAssembler {

    private final UserService userService;

    public PictureVOAssembler(UserService userService) {
        this.userService = userService;
    }

    public Map<Long, User> loadUsers(List<Picture> pictures) {
        Set<Long> userIds = pictures.stream().map(Picture::getUserId)
                .filter(userId -> userId != null && userId > 0)
                .collect(Collectors.toSet());
        if (userIds.isEmpty()) return Collections.emptyMap();
        return userService.listByIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, user -> user));
    }

    public void requireUsers(List<Picture> pictures, Map<Long, User> userMap) {
        for (Picture picture : pictures) {
            Long userId = picture.getUserId();
            ThrowUtils.throwIf(userId != null && userId > 0 && userMap.get(userId) == null,
                    ErrorCode.OPERATION_ERROR, "关联用户不存在");
        }
    }

    public PictureVO toVO(Picture picture, Map<Long, User> userMap) {
        PictureVO pictureVO = PictureVO.objToVo(picture);
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = userMap.get(userId);
            ThrowUtils.throwIf(user == null, ErrorCode.OPERATION_ERROR, "关联用户不存在");
            pictureVO.setUser(userService.getUserVO(user));
        }
        return pictureVO;
    }

    public List<PictureVO> toVOs(List<Picture> pictures) {
        Map<Long, User> userMap = loadUsers(pictures);
        requireUsers(pictures, userMap);
        List<PictureVO> result = new ArrayList<>(pictures.size());
        for (Picture picture : pictures) result.add(toVO(picture, userMap));
        return result;
    }
}