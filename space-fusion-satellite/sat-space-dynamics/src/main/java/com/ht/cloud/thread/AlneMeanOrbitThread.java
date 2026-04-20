package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.dto.formation.CalcMeanOrbitDTO;
import com.ht.cloud.model.dto.formation.QuerySatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteCtlDeployDTO;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.entity.BAlnesOrbitCtl;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.service.*;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
public class AlneMeanOrbitThread extends Thread {


    /*===================实体参数====================*/
    /**
     * 遥测开始时间
     */
    private LocalDateTime startTime;

    /**
     * 遥测结束时间
     */
    private LocalDateTime endTime;

    /**
     * 卫星信息
     */
    private BSatellite satellite;


    private OrbitalFormationParamCfg formationParamCfg;

    private  Long  orbitCtlId;

    /*========服务注入=========*/

   private IBAlnesOrbitCtlService alnesOrbitCtlService;
   private IBAlnesMeanOrbitService alnesMeanOrbitService;
   private IBSatelliteFormationParamService satelliteFormationParamService;

    public AlneMeanOrbitThread(BTelemetryPlan telemetryPlan, BSatellite satellite, OrbitalFormationParamCfg formationParamCfg) {
        super("[自动轨控规划] #" + satellite.getCnName());
        this.satellite = satellite;
        this.formationParamCfg = formationParamCfg;
        this.startTime = telemetryPlan.getActualStartTime().minusMinutes(5);
        this.endTime = telemetryPlan.getActualEndTime().plusMinutes(5);
    }


    public void initService(){
        //-------------------//
        alnesOrbitCtlService = SpringUtil.getBean(IBAlnesOrbitCtlService.class);
        alnesMeanOrbitService = SpringUtil.getBean(IBAlnesMeanOrbitService.class);
        satelliteFormationParamService = SpringUtil.getBean(IBSatelliteFormationParamService.class);
    }


    @Override
    public void run() {
        try {
            initService();
            starHandle();
        }catch (Exception e){
           log.error("计算异常",e);
            alnesOrbitCtlService.saveMeaOrbitLogs(satellite.getId(),e.getMessage());
        }
    }

    public void starHandle(){
        alnesMeanOrbitService.calcMeanOrbit(new CalcMeanOrbitDTO(startTime,endTime,satellite.getId()),formationParamCfg);
        //开始判断圈次
        BAlnesOrbitCtl alnesOrbitCtl = new BAlnesOrbitCtl(satellite.getId(), 0, StrUtil.EMPTY_JSON, IdUtil.getSnowflakeNextId(), formationParamCfg.getCreateBy(), startTime, endTime);
        alnesOrbitCtl.setGroupPlan(Boolean.TRUE);
        alnesOrbitCtl.setId(IdUtil.getSnowflakeNextId());
        orbitCtlId = alnesOrbitCtl.getId();
        alnesOrbitCtlService.save(alnesOrbitCtl);
        try {
            startValidTelemetryPlan();
        }catch (Exception e){
            alnesOrbitCtlService.printCalcError(e.getMessage(), orbitCtlId);
        }
    }

    private void startValidTelemetryPlan() {
        BTelemetryPlan lastPlan = SpringUtil.getBean(IBTelemetryPlanService.class).lambdaQuery()
                .eq(BTelemetryPlan::getSatelliteId, satellite.getId())
                .lt(BTelemetryPlan::getActualStartTime, startTime)
                .orderByDesc(BTelemetryPlan::getActualStartTime)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        long betweenMin = LocalDateTimeUtil.between(lastPlan.getActualStartTime(), startTime, ChronoUnit.MINUTES);
        if (betweenMin < formationParamCfg.getPlanInvMinute()) {
            String msg = String.format("判定【首圈】无效,与上一圈时间间隔【%s】分钟，不满足【%s】分钟", betweenMin, formationParamCfg.getPlanInvMinute());
            alnesOrbitCtlService.printCalcError(msg, orbitCtlId);
            return;
        }
        //开始启动轨控
        satelliteFormationParamService.startAutoCalcCtlDeploy(new SatelliteCtlDeployDTO(satellite.getId(),orbitCtlId, formationParamCfg.getStationId()));
    }


}
