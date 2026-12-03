package com.rq.tuyunthinktank.vector;

import com.rq.tuyunthinktank.config.TuyunProperties;
import com.rq.tuyunthinktank.exception.BusinessException;
import com.rq.tuyunthinktank.exception.ErrorCode;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 图片匹配结果的统一分页和参数校验。 */
public final class PictureMatchPageFactory {

    private PictureMatchPageFactory() {
    }

    public static void validatePage(int current, int pageSize, TuyunProperties properties) {
        if (current <= 0 || pageSize <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "分页参数错误");
        }
        int maxPageSize = Math.max(1, properties.getBatch().getMaxPageSize());
        if (pageSize > maxPageSize) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "单页数量超过配置限制");
        }
    }

    public static Page<PictureMatchVO> toPage(List<PictureMatchVO> matches, int current, int pageSize) {
        Page<PictureMatchVO> page = new Page<>(current, pageSize, matches.size());
        long fromLong = (long) (current - 1) * pageSize;
        if (fromLong >= matches.size()) {
            page.setRecords(Collections.emptyList());
            return page;
        }
        int from = (int) fromLong;
        int to = (int) Math.min((long) matches.size(), fromLong + pageSize);
        page.setRecords(new ArrayList<>(matches.subList(from, to)));
        return page;
    }

    public static Page<PictureMatchVO> emptyPage(int current, int pageSize) {
        Page<PictureMatchVO> page = new Page<>(current, pageSize, 0);
        page.setRecords(Collections.emptyList());
        return page;
    }
}