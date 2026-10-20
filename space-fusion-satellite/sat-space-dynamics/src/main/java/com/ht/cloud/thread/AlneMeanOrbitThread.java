package com.ht.cloud.thread;

import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.dto.formation.CalcMeanOrbitDTO;
import com.ht.cloud.model.dto.formation.SatelliteCtlDeployDTO;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.service.IBAlnesMeanOrbitService;
import com.ht.cloud.service.IBAlnesOrbitChangeService;
import com.ht.cloud.service.IBAlnesOrbitCtlService;
import com.ht.cloud.service.IBSatelliteFormationParamService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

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

    /**
     * 遥测圈次ID
     */
    private Long telemetryPlanId;

    /*========服务注入=========*/

   private IBAlnesOrbitCtlService alnesOrbitCtlService;
   private IBAlnesMeanOrbitService alnesMeanOrbitService;
   private IBSatelliteFormationParamService satelliteFormationParamService;
   private IBAlnesOrbitChangeService alnesOrbitChangeService;

    public AlneMeanOrbitThread(BTelemetryPlan telemetryPlan, BSatellite satellite, OrbitalFormationParamCfg formationParamCfg) {
        super("[自动轨控规划] #" + satellite.getCnName());
        this.satellite = satellite;
        this.formationParamCfg = formationParamCfg;
        this.telemetryPlanId = telemetryPlan.getId();
        this.startTime = telemetryPlan.getActualStartTime().minusMinutes(5);
        this.endTime = telemetryPlan.getActualEndTime().plusMinutes(5);
    }


    public void initService(){
        //-------------------//
        alnesOrbitCtlService = SpringUtil.getBean(IBAlnesOrbitCtlService.class);
        alnesMeanOrbitService = SpringUtil.getBean(IBAlnesMeanOrbitService.class);
        satelliteFormationParamService = SpringUtil.getBean(IBSatelliteFormationParamService.class);
        alnesOrbitChangeService = SpringUtil.getBean(IBAlnesOrbitChangeService.class);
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
        //开始判断圈次
        BAlnesOrbitCtl alnesOrbitCtl = new BAlnesOrbitCtl(satellite.getId(), 0, StrUtil.EMPTY_JSON, IdUtil.getSnowflakeNextId(), formationParamCfg.getCreateBy(), startTime, endTime);
        alnesOrbitCtl.setGroupPlan(Boolean.TRUE);
        alnesOrbitCtl.setId(IdUtil.getSnowflakeNextId());
        orbitCtlId = alnesOrbitCtl.getId();
        alnesOrbitCtlService.save(alnesOrbitCtl);
        try {
            BAlnesMeanOrbit alnesMeanOrbit = alnesMeanOrbitService.calcMeanOrbit(new CalcMeanOrbitDTO(startTime,endTime,satellite.getId()),formationParamCfg,true);
            log.info("平根轨道计算成功 {} ",alnesMeanOrbit.getSatelliteAt());
            if(StrUtil.isNotBlank(alnesMeanOrbit.getMsg())){
                alnesOrbitCtl.setDescription(alnesMeanOrbit.getMsg());
                alnesOrbitCtlService .lambdaUpdate() .eq(BAlnesOrbitCtl::getId, orbitCtlId)
                        .set(BAlnesOrbitCtl::getDescription, alnesOrbitCtl.getDescription())
                        .update();
            }
            startValidTelemetryPlan(alnesMeanOrbit);
        }catch (Exception e){
            String errorMsg = e.getMessage();
            if(StrUtil.isNotBlank(alnesOrbitCtl.getDescription())){
                errorMsg = alnesOrbitCtl.getDescription()+" ; "+errorMsg;
            }
            alnesOrbitCtlService.printCalcError(errorMsg, orbitCtlId);
        }
    }

    private void startValidTelemetryPlan(BAlnesMeanOrbit alnesMeanOrbit) {
        BSatelliteFormationParam phaseParam = satelliteFormationParamService.lambdaQuery()
                .eq(BSatelliteFormationParam::getSatelliteId, satellite.getId())
                .eq(BSatelliteFormationParam::getRefSatelliteId, satellite.getId())
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.FORMATION_SATELLITE_CFG)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        if(ObjectUtil.isNotNull(phaseParam)){
            String msg = "当前星禁止自动规划";
            alnesOrbitCtlService.printCalcError(msg, orbitCtlId);
            return;
        }

        BTelemetryPlan lastPlan = getNextTelemetryPlan(startTime);
        long betweenMin = LocalDateTimeUtil.between(lastPlan.getActualStartTime(), startTime, ChronoUnit.MINUTES);
        if(betweenMin <= formationParamCfg.getSyncPlanMinute()){
            lastPlan = getNextTelemetryPlan(lastPlan.getActualStartTime());
            betweenMin = LocalDateTimeUtil.between(lastPlan.getActualStartTime(), startTime, ChronoUnit.MINUTES);
        }
        if (betweenMin < formationParamCfg.getPlanInvMinute()) {
            String msg = String.format("判定【首圈】无效,与上一圈时间间隔【%s】分钟，不满足【%s】分钟", betweenMin, formationParamCfg.getPlanInvMinute());
            alnesOrbitCtlService.printCalcError(msg, orbitCtlId);
            return;
        }
        //今日首圈入境：保存轨道变化量，失败不影响轨控主流程
        try {
            alnesOrbitChangeService.recordFirstCircleChange(alnesMeanOrbit, orbitCtlId, telemetryPlanId);
        } catch (Exception e) {
            log.error("轨道变化量计算失败 #{}", satellite.getCnName(), e);
        }
        satellite.transExpInf();
        //开始启动轨控
        satelliteFormationParamService.startAutoCalcCtlDeploy(new SatelliteCtlDeployDTO(satellite.getId(),orbitCtlId,satellite.getOrbitControlConfig(), formationParamCfg.getStationId()));
    }

    private BTelemetryPlan getNextTelemetryPlan(LocalDateTime dateTime) {
        return SpringUtil.getBean(IBTelemetryPlanService.class).lambdaQuery()
                .eq(BTelemetryPlan::getSatelliteId, satellite.getId())
                .lt(BTelemetryPlan::getActualStartTime, dateTime)
                .orderByDesc(BTelemetryPlan::getActualStartTime)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
     }

}
