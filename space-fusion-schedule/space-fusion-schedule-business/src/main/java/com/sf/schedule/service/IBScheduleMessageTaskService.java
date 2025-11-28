package com.sf.schedule.service;

import com.sf.core.model.bo.CommonResponse;
import com.sf.schedule.model.dto.ScheduleMessageAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteAndAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteDTO;
import com.sf.schedule.model.entity.BScheduleMessageTask;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-11-28
 */
public interface IBScheduleMessageTaskService extends IService<BScheduleMessageTask> {

    CommonResponse<?> add(ScheduleMessageAddDTO scheduleMessageAddDTO);

    CommonResponse<?> deleteData(ScheduleMessageDeleteDTO scheduleMessageDeleteDTO);

    CommonResponse<?> deleteAndAdd(ScheduleMessageDeleteAndAddDTO scheduleMessageDeleteAndAddDTO);
}
