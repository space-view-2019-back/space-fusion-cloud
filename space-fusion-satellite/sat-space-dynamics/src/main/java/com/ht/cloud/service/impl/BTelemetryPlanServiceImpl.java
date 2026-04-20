package com.ht.cloud.service.impl;

import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.dao.mapper.BTelemetryPlanMapper;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-04-02
 */
@Service
public class BTelemetryPlanServiceImpl extends ServiceImpl<BTelemetryPlanMapper, BTelemetryPlan> implements IBTelemetryPlanService {

    @Autowired
    private BTelemetryPlanMapper telemetryPlanMapper;

    @Override
    public BStation getStation(Long stationId) {
        return telemetryPlanMapper.getStation(stationId);
    }
}
