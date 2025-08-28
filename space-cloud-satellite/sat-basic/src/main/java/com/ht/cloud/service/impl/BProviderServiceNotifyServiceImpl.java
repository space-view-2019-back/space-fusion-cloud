package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProviderServiceNotifyMapper;
import com.ht.cloud.model.dto.hy.HyPlanAppNotifyDTO;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.service.IBProviderServiceNotifyService;
import com.ht.cloud.service.IBStationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-07-16
 */
@Service
@Slf4j
public class BProviderServiceNotifyServiceImpl extends ServiceImpl<BProviderServiceNotifyMapper, BProviderServiceNotify> implements IBProviderServiceNotifyService {

    @Autowired
    private IBStationService stationService;

    @Override
    public void pushPlanServiceNotify(BTelemetryPlan telemetryPlan) {
        pushPlanServiceNotify(HyPlanAppNotifyDTO.telemetryPlan(telemetryPlan.getSatelliteId()
                , telemetryPlan.getReceiveStationId()
                , telemetryPlan.getId()
                , telemetryPlan.getScheduledStartTime()
                , telemetryPlan.getScheduledEndTime()));
    }

    @Override
    public void pushPlanServiceNotify(BDataTransmissionTask dataTransmissionTask) {
        pushPlanServiceNotify(HyPlanAppNotifyDTO.dataTransmissionTask(dataTransmissionTask.getSatelliteId()
                , dataTransmissionTask.getStationId()
                , dataTransmissionTask.getId()
                , dataTransmissionTask.getScheduledStartTime()
                , dataTransmissionTask.getScheduledEndTime()));
    }

    public void pushPlanServiceNotify(HyPlanAppNotifyDTO appNotifyDTO) {
        // VirtualThreadExecutorSingleton.getInstance().execute(() -> {
        //     Map<String, Long> sateAutoMap = JacksonUtil.jsonToMap(enumerateService.getValue("SATELLITE_AUTO_LIST_HY"), String.class, Long.class);
        //     Map<Long, String> sateCodeMap = new HashMap<>();
        //     sateAutoMap.forEach((sateCode, sateId) -> {
        //         sateCodeMap.put(sateId, sateCode);
        //     });
        //     if (sateCodeMap.containsKey(appNotifyDTO.getSatelliteId())) {
        //         BStation station = stationService.getById(appNotifyDTO.getStationId());
        //         appNotifyDTO.setSatelliteCode("0x" + station.getBitMark());
        //         appNotifyDTO.setStationName(station.getName());
        //         appNotifyDTO.setSatelliteCode(sateCodeMap.get(appNotifyDTO.getSatelliteId()));
        //         log.info("发送寰宇资源申请通知");
        //         SatHttpUtil.execute(ServiceUtil.instance.getPlanStationHyAppNotify(), JacksonUtil.toJsonString(appNotifyDTO), null);
        //     }
        // });
    }

}
