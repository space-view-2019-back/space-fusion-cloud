package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.alibaba.nacos.client.naming.utils.CollectionUtils;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BTelemetryPlanMapper;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.enums.TaskStatusEnum;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IBStationService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.DateUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-05-26
 */
@Slf4j
@Service
public class BTelemetryPlanServiceImpl extends ServiceImpl<BTelemetryPlanMapper, BTelemetryPlan> implements IBTelemetryPlanService {

    @Autowired
    private IBSatelliteService satelliteService;


    @Autowired
    private IBStationService stationService;

    @Override
    public BTelemetryPlan getBlindLastPlan(Long satelliteId, BStation sendStation) {
        LocalDateTime now = DateUtil.nowWithoutMillisecond();
        List<BTelemetryPlan> telemetryPlanList = lambdaQuery().eq(BTelemetryPlan::getSatelliteId, satelliteId)
                .eq(BTelemetryPlan::getStatus, TaskStatusEnum.NORMAL.getStatus())
                .isNull(BTelemetryPlan::getActualEndTime)
                .between(BTelemetryPlan::getScheduledStartTime, now.minusMinutes(30), now.plusMinutes(30))
                .orderByAsc(BTelemetryPlan::getScheduledStartTime).list();
        if (CollectionUtils.isEmpty(telemetryPlanList)) {
            if (ObjectUtil.isNull(sendStation)) {
                throw new InvalidParamException("未有遥测信息，请选择地面站");
            }
            BSatellite satellite = satelliteService.lambdaQuery().select(BSatellite::getEnName).eq(BSatellite::getId, satelliteId).one();
            // 自主发送，创建圈次
            BTelemetryPlan telemetryPlan = BTelemetryPlan.makeAutoTelemetryPlan(sendStation.getId(), satellite.getPlanCode(now), now, satelliteId);
            telemetryPlan.setSendStation(sendStation);
            save(telemetryPlan);
            log.info("自动添加圈次:{}", telemetryPlan.getId());
            return telemetryPlan;
        }
        BTelemetryPlan telemetryPlan = telemetryPlanList.get(0);
        Duration duration = Duration.between(now, telemetryPlan.getScheduledStartTime());
        if (duration.toMinutes() > 30) {
            throw new InvalidParamException("计划开始时间： " + DateUtil.formatLocalDateTime(telemetryPlan.getScheduledStartTime()) + " ， 30分钟内可盲发指令");
        }
        sendStation = stationService.lambdaQuery().eq(BStation::getId, telemetryPlan.getReceiveStationId()).isNotNull(BStation::getBitMark).one();
        telemetryPlan.setSendStation(sendStation);
        return telemetryPlan;
    }

}
