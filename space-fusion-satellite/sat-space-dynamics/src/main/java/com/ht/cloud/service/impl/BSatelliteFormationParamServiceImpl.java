package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.dao.mapper.BSatelliteFormationParamMapper;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.bo.geo.StationVisibilityResult;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.dto.formation.*;
import com.ht.cloud.model.entity.*;
import com.ht.cloud.model.enums.SatelliteFormationParamTypeEnum;
import com.ht.cloud.service.*;
import com.ht.cloud.utils.GnssOrbitPropagatorUtil;
import com.ht.cloud.utils.MeanOrbitStationVisibilityAnalysisUtil;
import com.ht.cloud.utils.SatelliteFormationUtil;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.exception.MarkDataException;
import com.sf.core.factory.VirtualThreadExecutorSingleton;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.StrUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * <p>
 * 卫星相对参数表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-03-13
 */
@Slf4j
@Service
public class BSatelliteFormationParamServiceImpl extends ServiceImpl<BSatelliteFormationParamMapper, BSatelliteFormationParam> implements IBSatelliteFormationParamService {

    @Autowired
    private IBSatelliteService satelliteService;

    @Autowired
    private IBAlnesMeanOrbitService alnesMeanOrbitService;

    @Autowired
    private IBAlnesOrbitCtlService alnesOrbitCtlService;

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private BSatelliteFormationParamMapper satelliteFormationParamMapper;

    @Override
    public void startAutoCalcCtlDeploy(SatelliteCtlDeployDTO ctlDeployDTO) {
        log.info("startAutoCalcCtlDeploy : {}", JacksonUtil.toJsonString(ctlDeployDTO));
        Long localSatelliteId = ctlDeployDTO.getLocalSatelliteId(), basicSatelliteId = satelliteFormationParamMapper.getBasicSatelliteRecord().getBasicSatelliteId();
        if (ObjectUtil.isNull(basicSatelliteId)) {
            throw new InvalidParamException("未确定基准星");
        }
        if (localSatelliteId.equals(basicSatelliteId)) {
            throw new InvalidParamException("基准星和当前星位置一致");
        }
        BSatelliteFormationParam phaseParam = lambdaQuery()
                .eq(BSatelliteFormationParam::getSatelliteId, localSatelliteId)
                .eq(BSatelliteFormationParam::getRefSatelliteId, basicSatelliteId)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.RELATIVE_ARG_OF_LAT)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();

        if (ObjectUtil.isNull(phaseParam)) {
            throw new InvalidParamException("未配置【相对相位】");
        }
        BSatelliteFormationParam raanParam = lambdaQuery()
                .eq(BSatelliteFormationParam::getSatelliteId, localSatelliteId)
                .eq(BSatelliteFormationParam::getRefSatelliteId, basicSatelliteId)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.RELATIVE_RAAN)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        if (ObjectUtil.isNull(raanParam)) {
            throw new InvalidParamException("未配置【相对升交点赤经】");
        }
        BSatelliteFormationParam loacalParam = lambdaQuery()
                .eq(BSatelliteFormationParam::getSatelliteId, localSatelliteId)
                .eq(BSatelliteFormationParam::getType, SatelliteFormationParamTypeEnum.FORMATION_BASIC_PARAM)
                .isNotNull(BSatelliteFormationParam::getValueJson)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
        if (ObjectUtil.isNull(loacalParam)) {
            throw new InvalidParamException("未配置【构型参数】");
        }

        double deltaRAANRef = raanParam.getValue().doubleValue(), deltaArgOfLatRef = phaseParam.getValue().doubleValue();
        ctlDeployDTO.setDeltaRAANRef(deltaRAANRef);
        ctlDeployDTO.setBasicSatelliteId(basicSatelliteId);
        ctlDeployDTO.setDeltaArgOfLatRef(deltaArgOfLatRef);
        ctlDeployDTO.setPlanControlConfig(JacksonUtil.parseObject(loacalParam.getValueJson(), OrbitControlPlanConfig.class));
        Map<Long, Long> meanOrbitIdMap = satelliteService.lambdaQuery().in(BSatellite::getId, List.of(localSatelliteId, basicSatelliteId))
                .list().stream().collect(Collectors.toMap(BSatellite::getId, BSatellite::getLastMeanOrbitId));

        Map<Long, BAlnesMeanOrbit> meanOrbitMap = alnesMeanOrbitService.lambdaQuery().in(BAlnesMeanOrbit::getId,
                meanOrbitIdMap.values().stream().toList()
        ).list().stream().collect(Collectors.toMap(BAlnesMeanOrbit::getSatelliteId, Function.identity()));

        OrbitControllerConditionDTO orbitControllerConditionDTO = new OrbitControllerConditionDTO(ctlDeployDTO, meanOrbitMap.get(localSatelliteId), meanOrbitMap.get(basicSatelliteId));
        startManualCalcCtlDeploy(orbitControllerConditionDTO);

    }

    /**
     * 获取轨控配置(组网)
     *
     * @return 返回配置信息
     */
    @Override
    public OrbitalFormationParamCfg getGroupConfig() {
        return JacksonUtil.parseObject(satBasicFeignService.customDictGet(SatCustomDictGlobalConstant.ALNES_ORBIT_GROUP_CTL_CFG).getInfo(), OrbitalFormationParamCfg.class);
    }

    @Override
    public void manualCalc(SatelliteManualDeployDTO orbitalCtlManualCalcParamDTO) {
        BSatellite satellite = CacheManager.getSatellite(orbitalCtlManualCalcParamDTO.getLocalOrbit().getSatelliteId());

        String createBy = SpaceFusionStpUtil.getLoginInfo().getUsername();
        log.info("{} 【手动】轨控计划判定请求 {}",createBy, satellite.getCnName());
        VirtualThreadExecutorSingleton.getInstance().execute(() -> {
            BAlnesOrbitCtl alnesOrbitCtl = new BAlnesOrbitCtl(satellite.getId(), 1, StrUtil.EMPTY_JSON, IdUtil.getSnowflakeNextId(), createBy
                    , orbitalCtlManualCalcParamDTO.getBasicOrbit().getSatelliteStartAt(), orbitalCtlManualCalcParamDTO.getLocalOrbit().getSatelliteAt());
            alnesOrbitCtl.setGroupPlan(Boolean.TRUE);
            alnesOrbitCtl.setId(IdUtil.getSnowflakeNextId());
            alnesOrbitCtlService.save(alnesOrbitCtl);
            OrbitControllerConditionDTO orbitControllerConditionDTO = orbitalCtlManualCalcParamDTO.transDTO(alnesOrbitCtl.getId(), getGroupConfig().getStationId());
            startManualCalcCtlDeploy(orbitControllerConditionDTO);
        });
    }

    @Override
    public void startManualCalcCtlDeploy(OrbitControllerConditionDTO orbitControllerConditionDTO) {
        OrbitControllerResultDTO orbitControllerResultDTO = new OrbitControllerResultDTO(orbitControllerConditionDTO.getCtlDeployDTO());
        String retMsg = StrUtil.EMPTY;
        int status = 1;
        try {
            orbitControllerResultDTO.setFirstPlan(orbitControllerConditionDTO);
            SatelliteFormationUtil.calcOrbitControlPlan(orbitControllerConditionDTO,true,orbitControllerConditionDTO.getCtlDeployDTO().getPlanControlConfig().getAutoPlanDur(),0.00);

            BStation station = SpringUtil.getBean(IBTelemetryPlanService.class).getStation(orbitControllerConditionDTO.getCtlDeployDTO().getStationId());
            BAlnesMeanOrbit preLocalOrbit = orbitControllerConditionDTO.getLocalOrbit();
            //获取外推的数据
            SatelliteGnssData satelliteGnssData  = JacksonUtil.parseObject(preLocalOrbit.getLastGnssData(),SatelliteGnssData.class);
            int totalDay = orbitControllerConditionDTO.getCtlDeployDTO().getPlanControlConfig().getForecastDataDay();
            orbitControllerConditionDTO.getFureq13OrbitControlResult().setBatchNo(1);
            OrbitControllerConditionDTO firstControllerConditionDTO = null;
            FUREQ13_OrbitControlResultDTO resultDTO = orbitControllerConditionDTO.getFureq13OrbitControlResult().copyData();
            for (int idx = 1; idx < totalDay; idx++) {
                LocalDateTime now = preLocalOrbit.getSatelliteAt().plusDays(idx-1),endTime = now.plusHours(48);
                List<StationVisibilityResult> stationVisibilityResults =
                        new MeanOrbitStationVisibilityAnalysisUtil().analysisStationByMeanOrbit(preLocalOrbit,station,now,endTime);
                stationVisibilityResults.forEach(StationVisibilityResult::printMsg);
                //找出下一个首圈
                StationVisibilityResult nextStationVisibilityResult = findNextStationVisibilityResult(stationVisibilityResults,getGroupConfig());
                SatelliteGnssData nextTarGnssData =  GnssOrbitPropagatorUtil.j200ToWgp4Gnss(
                        GnssOrbitPropagatorUtil.propagateOrbit(satelliteGnssData,nextStationVisibilityResult.getStartTime().truncatedTo(ChronoUnit.SECONDS)
                                        ,satelliteService.getSatelliteExpInfo(preLocalOrbit.getSatelliteId()).getFactoryParameters())
                                .getFirst());
                BAlnesMeanOrbit nextLocalOrbit =  alnesMeanOrbitService.calcMeanOrbit(List.of(nextTarGnssData),
                        preLocalOrbit.getSatelliteId(), nextTarGnssData.getTime(),false);

                OrbitControllerConditionDTO nextControllerConditionDTO = orbitControllerConditionDTO.copyData(nextLocalOrbit);
                if(ObjectUtil.isNull(firstControllerConditionDTO)){
                    firstControllerConditionDTO = nextControllerConditionDTO;
                }
                SatelliteFormationUtil.calcOrbitControlPlan(nextControllerConditionDTO,false,1,resultDTO.getPlannedDeltaA());
                if (ObjectUtil.isNotNull(nextControllerConditionDTO.getFureq13OrbitControlResult())) {
                    nextControllerConditionDTO.getFureq13OrbitControlResult().setBatchNo(idx+1);
                    resultDTO.addResult(nextControllerConditionDTO.getFureq13OrbitControlResult());
                }
            }
            firstControllerConditionDTO.setFureq13OrbitControlResult(resultDTO);
            orbitControllerResultDTO.setForecastPlan(firstControllerConditionDTO);
        }catch (MarkDataException e) {
            retMsg = e.getMessage();
        } catch (Exception e) {
            retMsg = "轨道部署程序异常:  "+e.getMessage();
            status = 2;
            log.error(retMsg, e);
        }
        orbitControllerResultDTO.getFirstPlan().clearDeployDTO();
        if(ObjectUtil.isNotNull(orbitControllerResultDTO.getForecastPlan())){
            orbitControllerResultDTO.getForecastPlan().clearDeployDTO();
        }
        BAlnesOrbitCtl alnesOrbitCtl =  alnesOrbitCtlService.getById( orbitControllerResultDTO.getCtlDeployDTO().getOrbitCtlId());
        if(ObjectUtil.isNotNull(alnesOrbitCtl)){
            String errorMsg = retMsg;
            if(StrUtil.isNotBlank(alnesOrbitCtl.getDescription())){
                errorMsg = alnesOrbitCtl.getDescription()+" ; "+errorMsg;
            }
            alnesOrbitCtlService.lambdaUpdate().eq(BAlnesOrbitCtl::getId, orbitControllerResultDTO.getCtlDeployDTO().getOrbitCtlId())
                    .set(BAlnesOrbitCtl::getCondition, JacksonUtil.toJsonString(orbitControllerResultDTO))
                    .set(BAlnesOrbitCtl::getStatus, status)
                    .set(BAlnesOrbitCtl::getCalcEndTime, LocalDateTime.now())
                    .set(BAlnesOrbitCtl::getDescription, errorMsg)
                    .update();
        }


    }

    private StationVisibilityResult findNextStationVisibilityResult(List<StationVisibilityResult> stationVisibilityResults,OrbitalFormationParamCfg formationParamCfg) {
        AtomicReference<StationVisibilityResult> atomicReference = new AtomicReference<>(stationVisibilityResults.getFirst());
        for (int idx = 1; idx < stationVisibilityResults.size(); idx++) {
            StationVisibilityResult currentResult = stationVisibilityResults.get(idx);
            currentResult.printMsg();
            long betweenMin = LocalDateTimeUtil.between(atomicReference.get().getStartTime(), currentResult.getStartTime(), ChronoUnit.MINUTES);
            if (betweenMin >= formationParamCfg.getPlanInvMinute()) {
                return currentResult ;
            }
            atomicReference.set(currentResult);
        }
        throw  new InvalidParamException("未找到预报周期内次日首圈数据");
    }


    @Override
    public BAlnesBasicSatelliteRecord getBasicSatelliteRecord() {
        return satelliteFormationParamMapper.getBasicSatelliteRecord();
    }

    @Override
    public void updateBasicSatelliteId(String recordId) {
        satelliteFormationParamMapper.updateBasicSatelliteId(recordId);
    }

    @Override
    public List<BSatellite> satelliteList() {
        List<BSatellite> satelliteList = satelliteFormationParamMapper.satelliteList();
        if (CollectionUtil.isNotEmpty(satelliteList)) {
            for (BSatellite satellite : satelliteList) {
                OrbitControlPlanConfig orbitControlPlanConfig = JacksonUtil.parseObject(satellite.getEnName(), OrbitControlPlanConfig.class);
                satellite.setLabelName(satellite.getCnName());
                satellite.setCnName(String.format("%s【%s】",satellite.getCnName(),orbitControlPlanConfig.getSateCode()));
                satellite.setEnName(null);
                satellite.transExpInf();
            }
        }
        return satelliteList;
    }

}
