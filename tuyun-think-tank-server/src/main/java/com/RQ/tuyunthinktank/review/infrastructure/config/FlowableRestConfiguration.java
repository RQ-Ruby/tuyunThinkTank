package com.RQ.tuyunthinktank.review.infrastructure.config;

import com.RQ.tuyunthinktank.config.TuyunProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
@ConditionalOnProperty(prefix = "tuyun.flowable", name = "enabled", havingValue = "true", matchIfMissing = true)
public class FlowableRestConfiguration {

    @Bean("flowableRestTemplate")
    public RestTemplate flowableRestTemplate(RestTemplateBuilder builder, TuyunProperties properties) {
        TuyunProperties.Flowable flowable = properties.getFlowable();
        return builder
                .setConnectTimeout(Duration.ofMillis(flowable.getConnectTimeoutMs()))
                .setReadTimeout(Duration.ofMillis(flowable.getReadTimeoutMs()))
                .build();
    }
}
