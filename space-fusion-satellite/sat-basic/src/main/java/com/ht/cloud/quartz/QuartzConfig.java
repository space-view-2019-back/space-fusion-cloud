package com.ht.cloud.quartz;

import com.ht.cloud.constant.SatSystemGlobalConstant;
import org.quartz.Scheduler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.quartz.SchedulerFactoryBean;

/**
 * @program: SatManager
 * @description: Quartz配置
 * @author: JiachengLai
 * @create: 2020-01-16
 **/
@Configuration
public class QuartzConfig {

    @Bean
    public SchedulerFactoryBean schedulerFactoryBean() {
        SchedulerFactoryBean schedulerFactoryBean = new SchedulerFactoryBean();
        schedulerFactoryBean.setOverwriteExistingJobs(true);// 覆盖已存在的任务
        schedulerFactoryBean.setStartupDelay(SatSystemGlobalConstant.QUARTZ_START_DELAY_TIME);// 延时10秒启动定时任务，避免系统未完全启动却开始执行定时任务的情况
        return schedulerFactoryBean;
    }

    // 创建schedule
    @Bean(name = "scheduler")
    public Scheduler scheduler() {
        return schedulerFactoryBean().getScheduler();
    }
}
