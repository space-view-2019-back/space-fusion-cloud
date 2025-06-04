package com.ht.cloud.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.CustomizableThreadFactory;

import java.util.concurrent.Executor;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Configuration
public class ThreadPoolConfig {

    // 状态轮询专用线程池
    @Bean("statusPollingPool")
    public Executor statusPollingExecutor() {
        int coreSize = Runtime.getRuntime().availableProcessors() * 2;
        int maxSize = Runtime.getRuntime().availableProcessors() * 4;

        return new ThreadPoolExecutor(
                coreSize,
                maxSize,
                30, TimeUnit.SECONDS,  // 空闲线程存活时间
                new LinkedBlockingQueue<>(1000),  // 有界队列防止OOM
                new CustomizableThreadFactory("status-poll-"),
                new ThreadPoolExecutor.CallerRunsPolicy()  // 饱和策略
        );
    }

}
