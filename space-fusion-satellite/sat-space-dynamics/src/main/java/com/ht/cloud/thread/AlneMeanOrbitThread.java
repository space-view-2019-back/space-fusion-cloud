package com.ht.cloud.thread;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.google.common.util.concurrent.AtomicDouble;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.dto.OrbitalCtlParamDTO;
import com.ht.cloud.model.dto.formation.OrbitalFormationParamDTO;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteMeaOrbitCalc;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.service.IBAlnesOrbitCtlService;
import com.ht.cloud.service.IBTelemetryPlanService;
import com.ht.cloud.service.ITDBPackageDataService;
import com.sf.api.feign.SatSpaceDynamicsFeignService;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import lombok.extern.slf4j.Slf4j;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;

@Slf4j
public class AlneMeanOrbitThread extends Thread {


    /*===================实体参数====================*/
    /**
     * 遥测圈次
     */
    private BTelemetryPlan telemetryPlan;

    /**
     * 卫星信息
     */
    private BSatellite satellite;


    private OrbitalFormationParamCfg formationParamCfg;


    public AlneMeanOrbitThread(BTelemetryPlan telemetryPlan, BSatellite satellite, OrbitalFormationParamCfg formationParamCfg) {
        super("平根生成 #" + satellite.getCnName());
        this.satellite = satellite;
        this.telemetryPlan = telemetryPlan;
        this.formationParamCfg = formationParamCfg;
        this.telemetryPlan.setActualStartTime(telemetryPlan.getActualStartTime().minusMinutes(5));
        this.telemetryPlan.setActualEndTime(telemetryPlan.getActualEndTime().plusMinutes(5));
    }


    @Override
    public void run() {
        try {
            starHandle();
        }catch (InvalidParamException e){
            log.error(e.getMessage());
            SpringUtil.getBean(IBAlnesOrbitCtlService.class).saveMeaOrbitLogs(satellite.getId(),e.getMessage());
        }catch (Exception e){
            log.error(e.getMessage());
            SpringUtil.getBean(IBAlnesOrbitCtlService.class).saveMeaOrbitLogs(satellite.getId(),"未知异常");
        }
    }

    public void starHandle(){
        log.info("{}，查询时间段【{}】~【{}】", getName(), LocalDateTimeUtil.formatNormal(telemetryPlan.getActualStartTime()), LocalDateTimeUtil.formatNormal(telemetryPlan.getActualEndTime()));
        // 4.1.7 TOD坐标系轨道根数计算（FUREQ5）
        BPackage bPackage = CacheManager.getBPackage(telemetryPlan.getSatelliteId(), formationParamCfg.getPackageCode());
        //关联的包ID
        Long[] pkgIds = new Long[]{bPackage.getId()};
        /* 先找出对应的包数据 */
        Set<BPackageData> packageDataSet = SpringUtil.getBean(ITDBPackageDataService.class)
                .query(pkgIds, TimeTypeEnum.SATELLITE_TIME, new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME},
                        Boolean.FALSE, telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
        if (CollectionUtil.isEmpty(packageDataSet)) {
            String msg = String.format("【%s】~【%s】时间段无[实时数据]！！！", telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
            throw new InvalidParamException(msg);
        }
        OrbitalFormationParamDTO gnssParamDto  = OrbitalFormationParamDTO.makeData(packageDataSet, formationParamCfg, satellite.getId());
        if(ObjectUtil.isNull(gnssParamDto)){
            String msg = String.format("【%s】~【%s】时间段无[定位GPS数据]！！！", telemetryPlan.getActualStartTime(), telemetryPlan.getActualEndTime());
            throw new InvalidParamException(msg);
        }
        SatelliteGnssData gnssData = gnssParamDto.trans();
        //计算得到轨道周期
        int periodMin = calcPeriodMin(gnssData);
        /* 先找出对应的包数据 */
        Set<BPackageData> allPackageDataSet = SpringUtil.getBean(ITDBPackageDataService.class)
                .query(pkgIds, TimeTypeEnum.SATELLITE_TIME, new TelemetryTypeEnum[]{TelemetryTypeEnum.REALTIME,TelemetryTypeEnum.DELAYED},
                        Boolean.FALSE, gnssData.getTime().minusMinutes(periodMin), gnssData.getTime());
        List<OrbitalFormationParamDTO> gnssParamDtoList  = OrbitalFormationParamDTO.makeDataList(allPackageDataSet, formationParamCfg, satellite.getId());
        if (gnssParamDtoList.size() < formationParamCfg.getMinGnssSize()) {
            String msg = String.format("GNSS 有效定位数据量为【%s】个，不满足【%s】个",gnssParamDtoList.stream(),formationParamCfg.getMinGnssSize());
            throw new InvalidParamException(msg);
        }
        SatelliteMeaOrbitCalc satelliteMeaOrbitCalc = new SatelliteMeaOrbitCalc(satellite.getId(),gnssParamDto.getTime());
        satelliteMeaOrbitCalc.setTelemetryPlanId(telemetryPlan.getId());
        satelliteMeaOrbitCalc.setGnssDataList(gnssParamDtoList.stream().map(OrbitalFormationParamDTO::trans).toList());
        //游轨道服务，进行平根转换
        calcMeaOrbit(satelliteMeaOrbitCalc);
    }

    private int calcPeriodMin(SatelliteGnssData gnssData) {
        try {
            return SpringUtil.getBean(SatSpaceDynamicsFeignService.class).getOrbitPeriodByGnss(gnssData).getInfo();
        } catch (Exception e) {
            throw new InvalidParamException("【轨道周期】计算异常");
        }
    }

    private void calcMeaOrbit(SatelliteMeaOrbitCalc meaOrbitCalc ) {
        try {
             SpringUtil.getBean(SatSpaceDynamicsFeignService.class).meaOrbitCalcByGnss(meaOrbitCalc);
        } catch (Exception e) {
            throw new InvalidParamException("【平根轨道】计算异常");
        }
    }


}
