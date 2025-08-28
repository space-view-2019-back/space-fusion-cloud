package com.ht.cloud.quartz;

import cn.hutool.extra.spring.SpringUtil;
import com.ht.cloud.model.entity.SScheduleJob;
import lombok.extern.slf4j.Slf4j;
import org.quartz.Job;
import org.quartz.JobExecutionContext;

import java.lang.reflect.Method;

/**
 * @program: SatManager
 * @description: 任务调度工厂
 * @author: JiachengLai
 * @create: 2020-01-16
 **/
@Slf4j
public class QuartzFactory implements Job {

    @Override
    public void execute(JobExecutionContext jobExecutionContext) {
        // 获取调度数据
        SScheduleJob scheduleJob = (SScheduleJob) jobExecutionContext.getMergedJobDataMap().get("scheduleJob");
        Object object = SpringUtil.getBean(scheduleJob.getBeanName());
        try {
            // 利用反射执行对应方法
            Method method = object.getClass().getMethod(scheduleJob.getMethodName(), JobExecutionContext.class);
            method.invoke(object, jobExecutionContext);
        } catch (Exception e) {
            log.error("msg", e);
        }
    }
}