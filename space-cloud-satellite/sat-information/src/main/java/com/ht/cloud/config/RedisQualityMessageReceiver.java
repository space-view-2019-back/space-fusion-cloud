package com.ht.cloud.config;

import com.ht.cloud.service.IBTelemetryPlanService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class RedisQualityMessageReceiver {

    @Autowired
    private IBTelemetryPlanService telemetryPlanService;

    public void receiveMessage(String telemetryPlanId, String channel) {
        telemetryPlanService.pushTelemetryQualityVo(telemetryPlanId);
    }

}
