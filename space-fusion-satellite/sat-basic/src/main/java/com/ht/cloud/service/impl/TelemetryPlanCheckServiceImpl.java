package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.constant.SatRocketMQGlobalConstant;
import com.ht.cloud.constant.SatSystemGlobalConstant;
import com.ht.cloud.model.bo.DingTalkMessage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.entity.DCustomDict;
import com.ht.cloud.model.enums.DingTalkLogEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.IDCustomDictService;
import com.ht.cloud.service.ITelemetryPlanCheckService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.StrUtil;
import com.sf.mq.service.IRocketMQService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 遥测计划检查服务实现
 */
@Slf4j
@Service("telemetryPlanCheckService")
public class TelemetryPlanCheckServiceImpl implements ITelemetryPlanCheckService {

    @Autowired
    private IBSatelliteService satelliteService;
    @Autowired
    private IBTelemetryPlanService telemetryPlanService;
    @Autowired
    private IDCustomDictService customDictService;
    @Autowired
    private IRocketMQService rocketMQService;

    /**
     * 定时任务入口（timer 包下 TelemetryPlanCheckTimer 触发）
     */
    @Override
    public void dailyTelemetryPlanCheck() {
        LocalDate today = LocalDate.now();
        String report = checkTelemetryPlans(today, today);
        if (report == null) {
            log.info("所有卫星在{}的0:00-23:59时间段都有遥测计划，无需发送通知", today);
            return;
        }
        String message = "【每日遥测计划检查】" + today + "\n\n" + report;
        sendDingTalk(message);
    }

    @Override
    public String checkTelemetryPlans(LocalDate startDate, LocalDate endDate) {
        // 从 d_custom_dict 读取参与检查的卫星 en_name 列表
        DCustomDict dict = customDictService.lambdaQuery()
                .eq(DCustomDict::getLabel, SatCustomDictGlobalConstant.TELEMETRY_PLAN_CHECK_SAT_LIST).one();
        if (dict == null || StrUtil.isBlank(dict.getValue())) {
            log.warn("d_custom_dict 未配置 {} 或 value 为空，跳过遥测计划检查",
                    SatCustomDictGlobalConstant.TELEMETRY_PLAN_CHECK_SAT_LIST);
            return null;
        }
        List<String> enNames = JacksonUtil.jsonToList(dict.getValue(), String.class);
        if (CollectionUtil.isEmpty(enNames)) {
            return null;
        }
        List<BSatellite> satellites = satelliteService.lambdaQuery()
                .eq(BSatellite::getStatus, Boolean.TRUE)
                .in(BSatellite::getEnName, enNames).list();
        if (CollectionUtil.isEmpty(satellites)) {
            return null;
        }

        Map<String, List<String>> missingPlans = new LinkedHashMap<>();
        for (BSatellite satellite : satellites) {
            List<String> missingDays = new ArrayList<>();
            LocalDate currentDate = startDate;
            while (!currentDate.isAfter(endDate)) {
                LocalDateTime dayStart = currentDate.atStartOfDay();
                LocalDateTime dayEnd = currentDate.atTime(23, 59, 0);
                Long count = telemetryPlanService.lambdaQuery()
                        .eq(BTelemetryPlan::getSatelliteId, satellite.getId())
                        .between(BTelemetryPlan::getScheduledStartTime, dayStart, dayEnd)
                        .isNotNull(BTelemetryPlan::getPeriodNum)
                        .count();
                if (count == 0) {
                    missingDays.add(currentDate.toString());
                }
                currentDate = currentDate.plusDays(1);
            }
            if (CollectionUtil.isNotEmpty(missingDays)) {
                missingPlans.put(satellite.getCnName(), missingDays);
            }
        }

        if (missingPlans.isEmpty()) {
            return null;
        }
        StringBuilder report = new StringBuilder("以下卫星在指定日期的0:00-23:59时间段内没有进行指令发送：\n\n");
        missingPlans.forEach((satName, days) ->
                report.append(satName).append("：\n  ").append(String.join(", ", days)).append("\n\n"));
        log.info("遥测计划检查报告：\n{}", report);
        return report.toString();
    }

    /**
     * 通过 RocketMQ -> 钉钉机器人链路发送告警
     */
    private void sendDingTalk(String message) {
        DingTalkMessage dingTalkMsg = new DingTalkMessage(SatSystemGlobalConstant.SYS_SATELLITE_ID,
                "每日遥测计划检查", message, DingTalkLogEnum.TELEMETRY_PLAN_CHECK);
        rocketMQService.asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG
                .concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
        log.info("遥测计划检查结果已发送至钉钉");
    }
}
