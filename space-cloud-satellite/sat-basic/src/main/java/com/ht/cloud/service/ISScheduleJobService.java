package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.SScheduleJob;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-06-18
 */
public interface ISScheduleJobService extends IService<SScheduleJob> {
    /**
     * 新增定时任务
     */
    void add(SScheduleJob job);

    /**
     * 启动定时任务
     */
    void start(Long id);

    /**
     * 暂停定时任务
     */
    void pause(Long id);

    /**
     * 删除定时任务
     */
    void delete(Long id);

    /**
     * 启动所有定时任务
     */
    void startAllJob();

    /**
     * 暂停所有定时任务
     */
    void pauseAllJob();
}
