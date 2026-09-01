package com.ht.cloud.timer;

import com.ht.cloud.service.ITelemetryPlanCheckService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * 遥测计划检查定时任务
 */
@Slf4j
@Component
public class TelemetryPlanCheckTimer {

    @Autowired
    private ITelemetryPlanCheckService telemetryPlanCheckService;

    /**
     * 每分钟执行一次遥测计划检查
     */
//    @Scheduled(cron = "0 * * * * ?")
    public void runDailyTelemetryPlanCheck() {
        telemetryPlanCheckService.dailyTelemetryPlanCheck();
    }
}
