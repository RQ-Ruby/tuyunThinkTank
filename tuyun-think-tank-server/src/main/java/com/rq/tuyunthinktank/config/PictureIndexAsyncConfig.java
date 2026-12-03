package com.rq.tuyunthinktank.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * 图片外部索引异步执行器。
 *
 * <p>向量和图谱同步在 MySQL 事务提交后执行，单个任务失败不影响审核发布。</p>
 */
@Configuration
@EnableAsync
public class PictureIndexAsyncConfig {

    @Bean("pictureIndexExecutor")
    public Executor pictureIndexExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(200);
        executor.setThreadNamePrefix("picture-index-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.initialize();
        return executor;
    }
}
