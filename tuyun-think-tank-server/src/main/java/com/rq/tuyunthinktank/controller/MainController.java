package com.rq.tuyunthinktank.controller;

import com.rq.tuyunthinktank.common.BaseResponse;
import com.rq.tuyunthinktank.common.ResultUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 测试
 */
@RestController
@RequestMapping("/")
public class MainController {

    /**
     * @return: com.rq.tuyunthinktank.common.BaseResponse<java.lang.String>
     */
    @GetMapping("/health")
    public BaseResponse<String> health() {
        return ResultUtils.success("基础框架搭建完毕");
    }
}
