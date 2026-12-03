package com.RQ.tuyunthinktank.service.impl;

import com.RQ.tuyunthinktank.model.dto.picture.PictureQueryRequest;
import com.RQ.tuyunthinktank.model.entity.Picture;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PictureServiceImplQueryWrapperTest {

    @Test
    void sortFieldProducesSingleOrderByClause() {
        PictureServiceImpl service = new PictureServiceImpl();
        PictureQueryRequest request = new PictureQueryRequest();
        request.setSortField("updateTime");
        request.setSortOrder("ascend");

        QueryWrapper<Picture> wrapper = service.getQueryWrapper(request);
        String sql = wrapper.getSqlSegment();

        assertTrue(sql.contains("ORDER BY updateTime ASC"));
        assertEquals(1, count(sql, "ORDER BY"));
    }

    private int count(String source, String target) {
        int count = 0;
        int index = 0;
        while ((index = source.indexOf(target, index)) >= 0) {
            count++;
            index += target.length();
        }
        return count;
    }
}