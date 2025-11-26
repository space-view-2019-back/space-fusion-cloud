package com.ht.cloud.factory;

import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.TelemetryFrameDataMessage;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.vo.TelemetryParseConfig;
import com.ht.cloud.telemetry.frame.AlnesTypeTelemetryFrame;
import com.ht.cloud.telemetry.frame.BaseTelemetryFrame;
import com.ht.cloud.telemetry.frame.BdsTelemetryFrame;
import com.ht.cloud.telemetry.frame.RegularTelemetryFrame;
import lombok.extern.slf4j.Slf4j;

/**
 * @program: sat-manager-cloud
 * @description: 遥测帧处理类的简单工厂模式
 * @author: JiachengLai
 * @create: 2021-04-06
 **/

@Slf4j
public class TelemetryFrameFactory {
    public static BaseTelemetryFrame makeTelemetryFrame(TelemetryFrameDataMessage message) {
        BSatellite satellite = CacheManager.getBSatellite(message.getSatelliteId());
        TelemetryParseConfig parseConfig = message.getParseConfig();
        BSatellite.FrameTypeEnum frameType = satellite.getFrameType();
        try {
            switch (frameType) {
                case REGULAR -> {
                    if(message.isBds()){
                        return new BdsTelemetryFrame(satellite, parseConfig, message.getData());
                    }
                    return new RegularTelemetryFrame(satellite, parseConfig, message.getData());
                }
                case ALNES -> {
                    return new AlnesTypeTelemetryFrame(satellite, parseConfig, message.getData());
                }
                default -> log.error("TelemetryFrameFactory创建子类失败，错误的frameType类型");
            }
        } catch (Exception e) {
            log.error("TelemetryFrameFactory创建子类失败！", e);
        }
        return null;
    }
}
