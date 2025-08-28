package com.ht.cloud.thread;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.ht.cloud.model.bo.CxwPushConfig;
import com.ht.cloud.model.bo.CxwPushDetailConfig;
import com.ht.cloud.model.entity.BAisHistory;
import com.ht.cloud.utils.ServiceUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;


@Slf4j
public class AisReceiveMonitoryThread extends Thread {
    public AisReceiveMonitoryThread() {
        super("AIS数据接收监视");
    }

    @Override
    public void run() {
        CxwPushConfig cxwPushConfig = ServiceUtil.instance.getSatelliteService().getCxyPushConfig();
        LocalDateTime now = LocalDateTime.now();
        cxwPushConfig.getDetailConfigList().stream().filter(CxwPushDetailConfig::isEnable).forEach(cxwPushDetailConfig -> {
            LocalDateTime startTime = now.minusDays(cxwPushDetailConfig.getDay());
            long count = ServiceUtil.instance.getAisHistoryService().lambdaQuery()
                    .eq(BAisHistory::getSatelliteId, cxwPushDetailConfig.getSatelliteId())
                    .between(BAisHistory::getCreateTime, startTime, LocalDateTime.now())
                    .count();
            String message = String.format("%s # 在时间段【%s~%s】，共 %s 包数据", cxwPushDetailConfig.getSatName(), LocalDateTimeUtil.formatNormal(startTime), LocalDateTimeUtil.formatNormal(now), count);
            log.info(message);
            if (count < cxwPushDetailConfig.getCount()) {
                String messageDtl = String.format("，AIS数据包小于预期：%s 天 %s 包", cxwPushDetailConfig.getDay(), cxwPushDetailConfig.getCount());
                log.error("{}#{}", cxwPushDetailConfig.getSatName(), messageDtl);
                // DingTalkMessage dingTalkMsg = new DingTalkMessage(SatSystemGlobalConstant.SYS_SATELLITE_ID, DingTalkLogEnum.AIS_RECEIVE_ERROR.getDesc(), message + messageDtl, DingTalkLogEnum.AIS_RECEIVE_ERROR);
                // ServiceUtil.instance.getRocketMQService().asyncSendOrderly(SatRocketMQGlobalConstant.TOPIC_DING_TALK_MSG.concat(String.valueOf(dingTalkMsg.getSatelliteId())), dingTalkMsg);
            }
        });
    }

}
