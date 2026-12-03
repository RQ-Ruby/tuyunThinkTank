package com.rq.tuyunthinktank.vector;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PictureMatchPageFactoryTest {

    private final TuyunProperties properties = new TuyunProperties();

    @Test
    void toPagePreservesTotalsAndSlicesRequestedPage() {
        List<PictureMatchVO> matches = new ArrayList<>();
        for (int i = 0; i < 25; i++) matches.add(new PictureMatchVO());

        Page<PictureMatchVO> page = PictureMatchPageFactory.toPage(matches, 2, 10);

        assertEquals(25, page.getTotal());
        assertEquals(10, page.getRecords().size());
    }

    @Test
    void outOfRangePageReturnsEmptyRecordsWithOriginalTotal() {
        Page<PictureMatchVO> page = PictureMatchPageFactory.toPage(List.of(new PictureMatchVO()), 3, 10);

        assertEquals(1, page.getTotal());
        assertTrue(page.getRecords().isEmpty());
    }

    @Test
    void validatePageKeepsOriginalErrorMessages() {
        BusinessException invalid = assertThrows(BusinessException.class,
                () -> PictureMatchPageFactory.validatePage(0, 10, properties));
        assertEquals("分页参数错误", invalid.getMessage());

        BusinessException tooLarge = assertThrows(BusinessException.class,
                () -> PictureMatchPageFactory.validatePage(1, 21, properties));
        assertEquals("单页数量超过配置限制", tooLarge.getMessage());
    }
}