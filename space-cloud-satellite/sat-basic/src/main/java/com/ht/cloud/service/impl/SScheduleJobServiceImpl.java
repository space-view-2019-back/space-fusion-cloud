package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.SScheduleJobMapper;
import com.ht.cloud.model.entity.SScheduleJob;
import com.ht.cloud.model.enums.JobOperateEnum;
import com.ht.cloud.service.IQuartzService;
import com.ht.cloud.service.ISScheduleJobService;
import com.ht.cloud.utils.quartz.QuartzUtils;
import lombok.extern.slf4j.Slf4j;
import org.quartz.SchedulerException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */

@Slf4j
@Transactional
@Service
public class SScheduleJobServiceImpl extends ServiceImpl<SScheduleJobMapper, SScheduleJob> implements ISScheduleJobService {
    @Autowired
    @Lazy
    private IQuartzService IQuartzService;

    /**
     * 新增定时任务
     */
    @Override
    public void add(SScheduleJob job) {
        /* 若存在不能执行的任务则直接返回 */
        if (!QuartzUtils.isCanDoExpression(job.getCronExpression())) {
            log.error(job + "定时任务时间错误无法执行!");
            return;
        }

        /* 若存在相同名称的计划任务则直接返回 */
        long count = this.lambdaQuery().eq(SScheduleJob::getJobName, job.getJobName()).count();
        if (count > 0) {
            return;
        }

        /* 入库操作 */
        boolean save = this.save(job);
        if (!save) {
            log.error("定时任务入库失败!");
            return;
        }

        /* 加入job */
        try {
            IQuartzService.addJob(job);
        } catch (Exception e) {
            log.error("添加定时任务失败", e);
        }
    }

    /**
     * 开始定时任务
     */
    @Override
    public void start(Long id) {
        /* 更新库中对应定时任务状态为1 */
        this.lambdaUpdate().eq(SScheduleJob::getId, id).set(SScheduleJob::getStatus, 1).update();

        /* 获取对应id数据 */
        SScheduleJob scheduleJob = this.getById(id);

        /* 执行job */
        try {
            IQuartzService.operateJob(JobOperateEnum.START, scheduleJob);
        } catch (SchedulerException e) {
            log.error("msg", e);
        }
    }

    /**
     * 暂停定时任务
     */
    @Override
    public void pause(Long id) {
        this.lambdaUpdate().eq(SScheduleJob::getId, id).set(SScheduleJob::getStatus, 2).update();

        SScheduleJob scheduleJob = this.getById(id);

        /* 执行job */
        try {
            IQuartzService.operateJob(JobOperateEnum.PAUSE, scheduleJob);
        } catch (SchedulerException e) {
            log.error("msg", e);
        }
    }

    /**
     * 删除定时任务
     */
    @Override
    public void delete(Long id) {
        /* 根据id获取对应实体 */
        SScheduleJob scheduleJob = this.getById(id);
        if (scheduleJob == null) {
            return;
        }
        /* 从任务队列中删除该任务 */
        try {
            IQuartzService.operateJob(JobOperateEnum.DELETE, scheduleJob);
        } catch (SchedulerException e) {
            log.error("msg", e);
        }

        /* 从数据库中移除对象任务 */
        this.removeById(id);
    }

    /**
     * 开始全部定时任务
     */
    @Override
    public void startAllJob() {
        /* 将任务表中所有数据状态更新为1-开始 */
        this.lambdaUpdate().ne(SScheduleJob::getStatus, 1).set(SScheduleJob::getStatus, 1).update();

        /* 执行job */
        try {
            IQuartzService.startAllJob();
        } catch (SchedulerException e) {
            log.error("msg", e);
        }
    }

    /**
     * 暂停全部定时任务
     */
    @Override
    public void pauseAllJob() {
        /* 将任务表中所有数据状态更新为2-暂停 */
        this.lambdaUpdate().ne(SScheduleJob::getStatus, 2).set(SScheduleJob::getStatus, 2).update();

        /* 执行job */
        try {
            IQuartzService.pauseAllJob();
        } catch (SchedulerException e) {
            log.error("msg", e);
        }
    }

    public static void main(String[] args) {
        System.out.println(QuartzUtils.isCanDoExpression("17 34 11 26 05 ? 2021"));
    }
}