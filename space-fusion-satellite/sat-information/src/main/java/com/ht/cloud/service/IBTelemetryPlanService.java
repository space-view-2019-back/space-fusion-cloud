package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.TelemetryReceiveBO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.vo.NettyMessage;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-28
 */
public interface IBTelemetryPlanService extends IService<BTelemetryPlan> {


    List<BTelemetryPlan> queryStartTimeIsNullTelemetryPlan(Integer beforMinutes, Integer afterMinutes);

    /**
     * 卫星假出境，暂停指令发送
     *
     * @param planId 当前圈次ID
     */
    void suspendSendInstructions(Long planId, Long providerId, BSatellite satellite);

    /**
     * 遥测统计
     *
     * @param count
     * @param satellite
     * @param telemetryPlanId
     * @param start
     * @param end
     */
    void sendTelemetrySummary(int count, BSatellite satellite, Long telemetryPlanId, LocalDateTime start,
                              LocalDateTime end);

    /**
     * 上传遥测数据到OBS
     *
     * @param teTelemetryId
     * @param providerName
     * @param satellite
     * @param stationMark
     * @param time
     * @throws IOException
     */
    void uploadTelemetryToObs(Long teTelemetryId, String providerName, BSatellite satellite, String stationMark, LocalDateTime time) throws IOException;

    void receiveStart(TelemetryReceiveBO receiveInfo, BStation receiveStation, NettyMessage msg);

    void receiveEnd(TelemetryReceiveBO receiveInfo, BStation receiveStation);

    void pushTelemetryQualityVo(String telemetryPlanId);

    String getTelemetryQualityVo(String telemetryPlanId,LocalDateTime endTime);
}
