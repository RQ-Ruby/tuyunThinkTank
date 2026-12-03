package com.rq.tuyunthinktank.vector;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.service.PicturePermissionService;
import com.rq.tuyunthinktank.service.PictureService;
import com.rq.tuyunthinktank.service.PictureVOAssembler;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureSearchServiceKeywordTest {

    @Mock
    private PictureService pictureService;
    @Mock
    private PicturePermissionService picturePermissionService;
    @Mock
    private PictureVOAssembler pictureVOAssembler;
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
        when(pictureVOAssembler.loadUsers(anyList())).thenReturn(Map.of(7L, user(7L), 8L, user(8L)));
        when(pictureVOAssembler.toVO(any(Picture.class), anyMap())).thenAnswer(invocation -> new PictureVO());

        Page<PictureMatchVO> page = service.keywordSearch(new KeywordSearchRequest(), loginUser);

        assertEquals(2, page.getRecords().size());
        verify(pictureVOAssembler, times(1)).loadUsers(anyList());
    }

    @Test
    void keywordSearchOnlyBuildsVosForCurrentPage() {
        User loginUser = new User();
        loginUser.setId(99L);
        List<Picture> pictures = new ArrayList<>();
        for (long i = 1; i <= 25; i++) pictures.add(picture(i, i));
        when(pictureService.list(any(QueryWrapper.class))).thenReturn(pictures);
        when(picturePermissionService.filterViewable(anyList(), eq(loginUser))).thenReturn(pictures);
        when(pictureVOAssembler.loadUsers(anyList())).thenReturn(Map.of());
        when(pictureVOAssembler.toVO(any(Picture.class), anyMap())).thenAnswer(invocation -> new PictureVO());
        KeywordSearchRequest request = new KeywordSearchRequest();
        request.setCurrent(2);
        request.setPageSize(10);

        Page<PictureMatchVO> page = service.keywordSearch(request, loginUser);

        assertEquals(25, page.getTotal());
        assertEquals(10, page.getRecords().size());
        verify(pictureVOAssembler, times(10)).toVO(any(Picture.class), anyMap());
    }

    @Test
    void missingUserOutsideCurrentPageStillFails() {
        User loginUser = new User();
        loginUser.setId(99L);
        List<Picture> pictures = new ArrayList<>();
        for (long i = 1; i <= 25; i++) pictures.add(picture(i, i));
        when(pictureService.list(any(QueryWrapper.class))).thenReturn(pictures);
        when(picturePermissionService.filterViewable(anyList(), eq(loginUser))).thenReturn(pictures);
        when(pictureVOAssembler.loadUsers(anyList())).thenReturn(Map.of());
        doThrow(new BusinessException(ErrorCode.OPERATION_ERROR, "关联用户不存在"))
                .when(pictureVOAssembler).requireUsers(anyList(), anyMap());
        KeywordSearchRequest request = new KeywordSearchRequest();
        request.setCurrent(3);
        request.setPageSize(10);

        BusinessException error = assertThrows(BusinessException.class,
                () -> service.keywordSearch(request, loginUser));

        assertEquals("关联用户不存在", error.getMessage());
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