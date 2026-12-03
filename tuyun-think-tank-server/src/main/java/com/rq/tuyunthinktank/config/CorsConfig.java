package com.rq.tuyunthinktank.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.annotation.Resource;

/**
 * 全局跨域配置
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    @Resource
    private TuyunProperties tuyunProperties;
    /**
     * @return: void
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        // 全局跨域配置，覆盖所有请求
        registry.addMapping("/**")
                // 允许发送 Cookie 和认证信息
                .allowCredentials(tuyunProperties.getCors().isAllowCredentials())
                // 使用 allowedOriginPatterns 以支持通配符域名与 allowCredentials 共存
                .allowedOriginPatterns(tuyunProperties.getCors().getAllowedOriginPatterns().toArray(new String[0]))
                // 支持常见的 HTTP 方法
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                // 允许所有请求头
                .allowedHeaders("*")
                // 暴露所有响应头给前端
                .exposedHeaders("*");
    }
}
