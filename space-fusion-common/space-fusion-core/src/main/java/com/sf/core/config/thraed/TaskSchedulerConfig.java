package com.sf.core.config.thraed;

import lombok.NoArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.util.concurrent.ThreadPoolExecutor;

/**
 * @program: sat-manager-cloud-dev
 * @description: 自定义多线程的任务调度器，解决@Scheduled枚举单线程运行存在阻塞现象问题
 * @author: JiachengLai
 * @create: 2024-11-30
 **/
@Configuration
@EnableScheduling
@NoArgsConstructor
public class TaskSchedulerConfig {
    /**
     * 创建自定义的多线程任务调度器
     *
     * @return 线程池任务调度器
     */
    @Bean
    public ThreadPoolTaskScheduler taskScheduler() {
        ThreadPoolTaskScheduler scheduler = new ThreadPoolTaskScheduler();
        // 配置线程池大小
        scheduler.setPoolSize(20);
        // 设置线程名称前缀
        scheduler.setThreadNamePrefix("ScheduledTask-");
        // 配置任务丢失时的处理策略（例如抛出异常或忽略任务）
        scheduler.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return scheduler;
    }
}
