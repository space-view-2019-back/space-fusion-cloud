package com.ht.cloud.service;

import java.time.LocalDate;

/**
 * 遥测计划检查服务
 * 检查每日各卫星 0:00-23:59 时间段内是否有遥测计划（period_num 非空），
 * 存在缺失时通过 RocketMQ -> 钉钉机器人链路推送告警
 */
public interface ITelemetryPlanCheckService {

    /**
     * 定时任务入口（检查当天的遥测计划）
     */
    void dailyTelemetryPlanCheck();

    /**
     * 检查指定日期范围内每个卫星每天的遥测计划情况
     *
     * @param startDate 开始日期
     * @param endDate   结束日期
     * @return 缺失遥测计划的报告，全部正常时返回 null
     */
    String checkTelemetryPlans(LocalDate startDate, LocalDate endDate);
}
