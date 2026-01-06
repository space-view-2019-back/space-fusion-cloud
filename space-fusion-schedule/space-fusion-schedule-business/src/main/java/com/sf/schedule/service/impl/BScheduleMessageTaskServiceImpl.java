package com.sf.schedule.service.impl;

import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.schedule.model.dto.ScheduleMessageAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteAndAddDTO;
import com.sf.schedule.model.dto.ScheduleMessageDeleteDTO;
import com.sf.schedule.model.entity.BScheduleMessageTask;
import com.sf.schedule.dao.mapper.BScheduleMessageTaskMapper;
import com.sf.schedule.model.enums.ScheduleMessageStatusEnum;
import com.sf.schedule.service.IBScheduleMessageTaskService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-11-28
 */
@Service
public class BScheduleMessageTaskServiceImpl extends ServiceImpl<BScheduleMessageTaskMapper, BScheduleMessageTask> implements IBScheduleMessageTaskService {

    @Override
    public CommonResponse<?> add(ScheduleMessageAddDTO scheduleMessageAddDTO) {
        BScheduleMessageTask scheduleMessageTask = new BScheduleMessageTask();
        scheduleMessageTask.setBusId(scheduleMessageAddDTO.getBusId());
        scheduleMessageTask.setBusType(scheduleMessageAddDTO.getBusType());
        scheduleMessageTask.setTriggerTime(scheduleMessageAddDTO.getTriggerTime());
        scheduleMessageTask.setStatus(ScheduleMessageStatusEnum.NOT_NOTIFY);
        scheduleMessageTask.setCreateTime(LocalDateTime.now());
        boolean save = this.save(scheduleMessageTask);
        if (!save) {
            throw new InvalidParamException("保存失败！");
        }
        return CommonResponse.success();
    }

    @Override
    public CommonResponse<?> deleteData(ScheduleMessageDeleteDTO scheduleMessageDeleteDTO) {
        boolean remove = this.lambdaUpdate()
                .eq(BScheduleMessageTask::getBusId, scheduleMessageDeleteDTO.getBusId())
                .eq(BScheduleMessageTask::getBusType, scheduleMessageDeleteDTO.getBusType())
                .remove();
        if (!remove) {
            throw new InvalidParamException("删除失败！");
        }
        return CommonResponse.success();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<?> deleteAndAdd(ScheduleMessageDeleteAndAddDTO scheduleMessageDeleteAndAddDTO) {
        boolean remove = this.lambdaUpdate()
                .eq(BScheduleMessageTask::getBusId, scheduleMessageDeleteAndAddDTO.getBusId())
                .eq(BScheduleMessageTask::getBusType, scheduleMessageDeleteAndAddDTO.getBusType())
                .remove();
        if (!remove) {
            throw new InvalidParamException("清除原数据失败！");
        }
        BScheduleMessageTask scheduleMessageTask = new BScheduleMessageTask();
        scheduleMessageTask.setBusId(scheduleMessageDeleteAndAddDTO.getBusId());
        scheduleMessageTask.setBusType(scheduleMessageDeleteAndAddDTO.getBusType());
        scheduleMessageTask.setTriggerTime(scheduleMessageDeleteAndAddDTO.getTriggerTime());
        scheduleMessageTask.setStatus(ScheduleMessageStatusEnum.NOT_NOTIFY);
        scheduleMessageTask.setCreateTime(LocalDateTime.now());
        boolean save = this.save(scheduleMessageTask);
        if (!save) {
            throw new InvalidParamException("保存失败！");
        }
        return CommonResponse.success();
    }
}
