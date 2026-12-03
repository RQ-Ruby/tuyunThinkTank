package com.rq.tuyunthinktank.service;

import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.model.entity.Picture;
import com.rq.tuyunthinktank.model.entity.User;
import com.rq.tuyunthinktank.model.vo.PictureVO;
import com.rq.tuyunthinktank.model.vo.UserVO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PictureVOAssemblerTest {

    @Mock
    private UserService userService;

    @Test
    void toVOsLoadsAllUsersOnceAndPreservesPictureOrder() {
        Picture first = picture(1L, 7L);
        Picture second = picture(2L, 8L);
        when(userService.listByIds(anyCollection())).thenReturn(List.of(user(7L), user(8L)));
        when(userService.getUserVO(any(User.class))).thenAnswer(invocation -> new UserVO());
        PictureVOAssembler assembler = new PictureVOAssembler(userService);

        List<PictureVO> result = assembler.toVOs(List.of(first, second));

        assertEquals(1L, result.get(0).getId());
        assertEquals(2L, result.get(1).getId());
        verify(userService, times(1)).listByIds(anyCollection());
        verify(userService, times(2)).getUserVO(any(User.class));
    }

    @Test
    void missingUserStillFailsBeforeReturningVo() {
        Picture picture = picture(1L, 7L);
        when(userService.listByIds(anyCollection())).thenReturn(List.of());
        PictureVOAssembler assembler = new PictureVOAssembler(userService);

        BusinessException error = assertThrows(BusinessException.class,
                () -> assembler.toVOs(List.of(picture)));

        assertEquals("关联用户不存在", error.getMessage());
    }

    private Picture picture(Long id, Long userId) {
        Picture picture = new Picture();
        picture.setId(id);
        picture.setUserId(userId);
        return picture;
    }

    private User user(Long id) {
        User user = new User();
        user.setId(id);
        return user;
    }
}