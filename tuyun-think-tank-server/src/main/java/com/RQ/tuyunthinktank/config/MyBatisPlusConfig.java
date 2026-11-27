package com.RQ.tuyunthinktank.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan({"com.RQ.tuyunthinktank.mapper", "com.RQ.tuyunthinktank.agent.infrastructure.persistence.mapper", "com.RQ.tuyunthinktank.review.infrastructure.persistence.mapper"})
public class MyBatisPlusConfig {

    /**
     * @description 分页插件
     * @author RQ
     * @date 2025/6/2 下午2:43
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 分页插件
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
