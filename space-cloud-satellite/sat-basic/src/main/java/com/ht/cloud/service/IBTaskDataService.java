package com.ht.cloud.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.TaskDataHandleDTO;
import com.ht.cloud.model.entity.BTaskData;
import com.ht.cloud.model.enums.TaskDataTypeEnum;
import com.sf.core.model.bo.CommonResponse;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-03-22
 */
public interface IBTaskDataService extends IService<BTaskData> {

    /**
     * 任务数据分页展示
     *
     * @param page    分页条件
     * @param wrapper 查询条件
     */
    IPage<BTaskData> listPaging(Page<BTaskData> page, LambdaQueryWrapper<BTaskData> wrapper);

    CommonResponse<?> handleTaskData(BTaskData taskData, TaskDataHandleDTO handleInfo, TaskDataTypeEnum parentEnum);
}
