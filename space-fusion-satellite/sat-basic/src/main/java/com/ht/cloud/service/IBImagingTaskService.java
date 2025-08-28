package com.ht.cloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BImagingTask;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-09-16
 */
public interface IBImagingTaskService extends IService<BImagingTask> {
    /**
     * 成像任务分页展示
     *
     * @param page    分页条件
     * @param wrapper 查询条件
     */
    IPage<BImagingTask> listPaging(Page<BImagingTask> page, LambdaQueryWrapper<BImagingTask> wrapper);


    /**
     * 解决Mybatis-Plus 默认不更新字段中null字段问题
     */
    Boolean updateCompletely(BImagingTask task);
}
