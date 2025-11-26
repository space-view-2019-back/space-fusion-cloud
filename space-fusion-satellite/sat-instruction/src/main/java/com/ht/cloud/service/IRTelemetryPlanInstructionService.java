package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QueryInstructionQueueDto;
import com.ht.cloud.model.entity.RTelemetryPlanInstruction;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-04-26
 */
public interface IRTelemetryPlanInstructionService extends IService<RTelemetryPlanInstruction> {

    /**
     * 顺序更新
     *
     * @param sort
     * @param size
     * @param telemetryPlanId
     */
    void updateTelemetryPlanInstruction(Integer sort, Integer size, Long telemetryPlanId);

    void updateSendFlag(Long telemetryPlanId);

    void notifyEf(Long telemetryPlanId);

    String pushSendList(QueryInstructionQueueDto queueDto);

    List<RTelemetryPlanInstruction> getSendList(Long telemetryPlanId);

}
