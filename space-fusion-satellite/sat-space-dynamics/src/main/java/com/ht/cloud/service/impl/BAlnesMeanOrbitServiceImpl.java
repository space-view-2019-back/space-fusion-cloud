package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.date.LocalDateTimeUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.bo.OrbitalElements;
import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.dto.formation.CalcMeanOrbitDTO;
import com.ht.cloud.model.dto.formation.CalcVirtualMeanOrbitDTO;
import com.ht.cloud.model.dto.formation.QuerySatelliteGnssData;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.ht.cloud.dao.mapper.BAlnesMeanOrbitMapper;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBAlnesMeanOrbitService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.feign.ISatTelemetryStatisticsFeignService;
import com.ht.cloud.utils.SatelliteFormationUtil;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.sf.core.constant.SfCoreSystemGlobalConstant;
import com.sf.core.exception.InvalidParamException;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * <p>
 * 卫星轨道参数表 服务实现类
 * </p>
 *
 * @author Wh
 * @since 2026-03-31
 */
@Slf4j
@Service
public class BAlnesMeanOrbitServiceImpl extends ServiceImpl<BAlnesMeanOrbitMapper, BAlnesMeanOrbit> implements IBAlnesMeanOrbitService {


    @Autowired
    private BAlnesMeanOrbitMapper alnesMeanOrbitMapper;


    @Autowired
    private ISatTelemetryStatisticsFeignService satTelemetryStatisticsFeignService;

    @Autowired
    private IBSatelliteService satelliteService;

    @Override
    public List<BAlnesMeanOrbit> getLastData(List<Long> basicSatelliteIds) {
        return alnesMeanOrbitMapper.getLastData(basicSatelliteIds);
    }

    @Override
    public BAlnesMeanOrbit getLastMeanOrbitBefore(Long satelliteId, LocalDateTime satelliteAt) {
        if (ObjectUtil.isNull(satelliteId) || ObjectUtil.isNull(satelliteAt)) {
            return null;
        }
        return lambdaQuery()
                .eq(BAlnesMeanOrbit::getSatelliteId, satelliteId)
                .lt(BAlnesMeanOrbit::getSatelliteAt, satelliteAt)
                .orderByDesc(BAlnesMeanOrbit::getSatelliteAt)
                .last(SfCoreSystemGlobalConstant.LAST_ONE)
                .one();
    }

    @Override
    public BAlnesMeanOrbit calcMeanOrbit(CalcMeanOrbitDTO calcMeanOrbitDTO, OrbitalFormationParamCfg formationParamCfg,boolean saveMeanOrbit) {
        LocalDateTime startTime = calcMeanOrbitDTO.getStartTime(), endTime = calcMeanOrbitDTO.getEndTime();
        BSatellite satellite = CacheManager.getSatellite(calcMeanOrbitDTO.getSatelliteId());
        log.info("{}，查询时间段【{}】~【{}】", satellite.getCnName(), LocalDateTimeUtil.formatNormal(startTime), LocalDateTimeUtil.formatNormal(endTime));
        QuerySatelliteGnssData querySatelliteGnssData = new QuerySatelliteGnssData(satellite.getId(), formationParamCfg);
        querySatelliteGnssData.putQueryTime(startTime, endTime,Boolean.TRUE);
        List<SatelliteGnssData>  lastGnssDatas = satTelemetryStatisticsFeignService.queryGnssData(querySatelliteGnssData).getInfo();
        if(CollectionUtil.isEmpty(lastGnssDatas)){
            String msg = String.format("%s 至 %s 时间段，无有效[定位GPS数据]！！！",LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getStartTime()),LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getEndTime()));
            throw new InvalidParamException(msg);
        }
        SatelliteGnssData lastGnssData = lastGnssDatas.getLast();
        log.info("{}，最后一条数据的时间为【{}】", satellite.getCnName(), LocalDateTimeUtil.formatNormal(lastGnssData.getTime()));
        if(LocalDateTimeUtil.between(lastGnssData.getTime(), LocalDateTime.now(), ChronoUnit.SECONDS) > formationParamCfg.getPlanInvSec()){
            String msg = String.format("启动时刻距规划计算时间间隔不能晚于【%s】，GNSS有效时刻【%s】！！！", LocalDateTime.now().minusSeconds( formationParamCfg.getPlanInvSec()), lastGnssData.getTime());
            throw new InvalidParamException(msg);
        }
        //计算得到轨道周期
        int periodSec = calcPeriodSec(lastGnssData);
        querySatelliteGnssData.putQueryTime(lastGnssData.getTime().minusSeconds(periodSec), lastGnssData.getTime().plusMinutes(1),Boolean.FALSE);
        log.info("{}，查询批量GNSS数据 【{}】~【{}】", satellite.getCnName(), LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getStartTime()), LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getEndTime()));
        CommonResponse<List<SatelliteGnssData>>  commonResponse = satTelemetryStatisticsFeignService.queryGnssData(querySatelliteGnssData);
        if(!commonResponse.isStatus()){
            throw new InvalidParamException(commonResponse.getMsg());
        }
        List<SatelliteGnssData>  allGnssDatas = commonResponse.getInfo();
        if(ObjectUtil.isNull(allGnssDatas)){
            allGnssDatas = new ArrayList<>();
        }
        StringBuilder builder = new StringBuilder();
        if (allGnssDatas.size() < formationParamCfg.getMinGnssSize()) {
            String msg = String.format("%s 至 %s 时间段，有效定位数据量为【%s】个，不满足【%s】个, 采用【单点定轨】",LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getStartTime()),LocalDateTimeUtil.formatNormal(querySatelliteGnssData.getEndTime()) ,allGnssDatas.size(),formationParamCfg.getMinGnssSize());
            builder.append(msg);
            log.error("{} # {}",satellite.getCnName(),msg);
            allGnssDatas.clear();
            allGnssDatas.add(lastGnssData);
        }
        //进行平根转换
        BAlnesMeanOrbit alnesMeanOrbit = calcMeanOrbit(allGnssDatas, satellite.getId(), lastGnssData.getTime(),saveMeanOrbit);
        alnesMeanOrbit.setMsg(builder.toString());
        return alnesMeanOrbit;
    }

    @Override
    public BAlnesMeanOrbit calcVirtualMeanOrbit(CalcVirtualMeanOrbitDTO calcMeanOrbitDTO, OrbitalFormationParamCfg formationParamCfg) {
        BSatellite satellite = CacheManager.getSatellite(calcMeanOrbitDTO.getSatelliteId());
        List<SatelliteGnssData>  lastGnssDatas = calcMeanOrbitDTO.getGnssDataList();
        if(CollectionUtil.isEmpty(lastGnssDatas)){
            throw new InvalidParamException("无有效[定位GPS数据]！！！");
        }
        lastGnssDatas.sort(Comparator.comparing(SatelliteGnssData::getTime));
        SatelliteGnssData lastGnssData = lastGnssDatas.getLast(),firstGnssData = lastGnssDatas.getFirst();
        log.info("{}，GNSS时间段【{}】~【{}】", satellite.getCnName(), LocalDateTimeUtil.formatNormal(firstGnssData.getTime()), LocalDateTimeUtil.formatNormal(lastGnssData.getTime()));
        //计算得到轨道周期
        int periodSec = calcPeriodSec(lastGnssData);

        LocalDateTime startTime =  firstGnssData.getTime().minusSeconds(periodSec);

        lastGnssDatas.removeIf(item->item.getTime().isBefore(startTime));
        //进行平根转换
       return calcMeanOrbit(lastGnssDatas, satellite.getId(), lastGnssData.getTime(),false);
    }

    private int calcPeriodSec(SatelliteGnssData gnssData) {
        OrbitalElements orbitalElements = SatelliteFormationUtil.gnssToMeanElements(gnssData);
        return (int) SatelliteFormationUtil.calculateOrbitPeriod(orbitalElements.getSemiMajorAxis());
    }


    @Override
    public BAlnesMeanOrbit calcMeanOrbit(List<SatelliteGnssData> gnssDataList, Long satelliteId, LocalDateTime satelliteAt, boolean saveMeanOrbit) {
        OrbitalElements orbitalElements = SatelliteFormationUtil.getMeanElements(gnssDataList);
        BAlnesMeanOrbit meanOrbit = orbitalElements.transEty();
        meanOrbit.setSatelliteId(satelliteId);
        meanOrbit.setCreateAt(LocalDateTime.now());
        meanOrbit.setSatelliteStartAt(gnssDataList.getFirst().getTime());
        meanOrbit.setSatelliteAt(satelliteAt);
        meanOrbit.setOrbitalElements(SatelliteFormationUtil.todToJ2000(orbitalElements, AbsoluteDateUtil.utc8ToAbsoluteDate(satelliteAt)));
        meanOrbit.setJ2000Orbit(JacksonUtil.toJsonString(meanOrbit.getOrbitalElements()));
        meanOrbit.setLastGnssData(JacksonUtil.toJsonString(gnssDataList.getLast()));
        if(saveMeanOrbit){
            save(meanOrbit);
            satelliteService.lambdaUpdate().eq(BSatellite::getId,satelliteId)
                    .set(BSatellite::getLastMeanOrbitId,meanOrbit.getId())
                    .update();
        }
        return meanOrbit;
    }


}
