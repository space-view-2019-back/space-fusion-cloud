package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTelemetryPlan;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-05-26
 */
public interface IBTelemetryPlanService extends IService<BTelemetryPlan> {


    /**
     * 查询最近三十分钟的圈次，没有返回自动创建的
     */
    BTelemetryPlan getBlindLastPlan(Long satelliteId, BStation sendStation);

}
