package com.ht.cloud.service;

import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.baomidou.mybatisplus.extension.service.IService;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2026-04-02
 */
public interface IBTelemetryPlanService extends IService<BTelemetryPlan> {

    BStation getStation(Long stationId);
}
