package com.ht.cloud.service;

import com.ht.cloud.model.entity.SScheduleJob;
import com.ht.cloud.model.enums.JobOperateEnum;
import org.quartz.SchedulerException;

/**
 * @program: SatManager
 * @description:
 * @author: JiachengLai
 * @create: 2020-01-16
 **/

public interface IQuartzService {
    /**
     * 服务器启动执行定时任务
     */
    void timingTask();

    /**
     * 新增定时任务
     */
    void addJob(SScheduleJob job);

    /**
     * 操作定时任务
     */
    void operateJob(JobOperateEnum jobOperateEnum, SScheduleJob job) throws SchedulerException;

    /**
     * 启动所有任务
     */
    void startAllJob() throws SchedulerException;

    /**
     * 暂停所有任务
     */
    void pauseAllJob() throws SchedulerException;
}
