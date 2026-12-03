package com.RQ.tuyunthinktank.vector;

import com.RQ.tuyunthinktank.config.TuyunProperties;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.RQ.tuyunthinktank.model.entity.User;
import com.RQ.tuyunthinktank.model.vo.UserVO;
import com.RQ.tuyunthinktank.service.PicturePermissionService;
import com.RQ.tuyunthinktank.service.PictureService;
import com.RQ.tuyunthinktank.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureSearchServiceKeywordTest {

    @Mock
    private PictureService pictureService;
    @Mock
    private PicturePermissionService picturePermissionService;
    @Mock
    private UserService userService;
    @Spy
    private TuyunProperties tuyunProperties = new TuyunProperties();
    @InjectMocks
    private PictureSearchService service;

    @Test
    void keywordSearchLoadsUsersInOneBatch() {
        User loginUser = new User();
        loginUser.setId(9L);
        Picture first = picture(11L, 7L);
        Picture second = picture(12L, 8L);
        when(pictureService.list(any(QueryWrapper.class))).thenReturn(List.of(first, second));
        when(picturePermissionService.filterViewable(anyList(), eq(loginUser))).thenReturn(List.of(first, second));
        when(userService.listByIds(anyCollection())).thenReturn(List.of(user(7L), user(8L)));
        when(userService.getUserVO(any(User.class))).thenAnswer(invocation -> new UserVO());

        KeywordSearchRequest request = new KeywordSearchRequest();
        Page<PictureMatchVO> page = service.keywordSearch(request, loginUser);

        assertEquals(2, page.getRecords().size());
        verify(userService).listByIds(anyCollection());
    }

    private Picture picture(Long id, Long userId) {
        Picture picture = new Picture();
        picture.setId(id);
        picture.setUserId(userId);
        picture.setIsDraft(0);
        picture.setReviewStatus(1);
        return picture;
    }

    private User user(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}