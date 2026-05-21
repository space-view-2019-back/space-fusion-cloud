package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.dao.mapper.BTleMapper;
import com.ht.cloud.model.bo.OrbitalElements;
import com.ht.cloud.model.bo.SatelliteState;
import com.ht.cloud.model.dto.QuerySateFormationDto;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.vo.SateFormationVo;
import com.ht.cloud.service.IBTleService;
import com.ht.cloud.utils.date.AbsoluteDateUtil;
import com.ht.cloud.utils.orbit.OrbitUtil;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.utils.JacksonUtil;
import org.hipparchus.util.FastMath;
import org.orekit.time.AbsoluteDate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;


/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-09-02
 */
@Service
public class BTleServiceImpl extends ServiceImpl<BTleMapper, BTle> implements IBTleService {

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Autowired
    private BTleMapper tleMapper;

    @Override
    public SateFormationVo sateFormation(QuerySateFormationDto sateFormationDto) {
        Map<String, Long> satellteMap = pushEfSatelliteMap();
        Map<Long, BTle> satellteTleMap = getLastNewTle(satellteMap.values().stream().toList());
        if (satellteTleMap.size() != satellteMap.size()) {
            log.error("未匹配到相应的Tle");
            return null;
        }
        Long sateIdA = satellteMap.get("1018"), sateIdB = satellteMap.get("1019"), sateIdC = satellteMap.get("101A");
        BTle tleA = satellteTleMap.get(sateIdA), tleB = satellteTleMap.get(sateIdB), tleC = satellteTleMap.get(sateIdC);

        AbsoluteDate absoluteDate = AbsoluteDateUtil.utc8ToAbsoluteDate(sateFormationDto.getSatelliteTime());
        double argumentOfLatitude = OrbitUtil.forecastArgumentOfLatitude(new BTle(tleA.getTleLine1(), tleA.getTleLine2()), absoluteDate);

        double rad = FastMath.toDegrees(argumentOfLatitude);

        SatelliteState satelliteStateA = OrbitUtil.forecastSatelliteStateByTle(tleA, absoluteDate),
                satelliteStateB = OrbitUtil.forecastSatelliteStateByTle(tleB, absoluteDate),
                satelliteStateC = OrbitUtil.forecastSatelliteStateByTle(tleC, absoluteDate);


        double distanceAB = Math.sqrt(Math.pow((satelliteStateA.getX() - satelliteStateB.getX()) / 1000, 2)
                + Math.pow((satelliteStateA.getY() - satelliteStateB.getY()) / 1000, 2)
                + Math.pow((satelliteStateA.getZ() - satelliteStateB.getZ()) / 1000, 2)),
                distanceAC = Math.sqrt(Math.pow((satelliteStateA.getX() - satelliteStateC.getX()) / 1000, 2)
                        + Math.pow((satelliteStateA.getY() - satelliteStateC.getY()) / 1000, 2)
                        + Math.pow((satelliteStateA.getZ() - satelliteStateC.getZ()) / 1000, 2)),
                distanceBC = Math.sqrt(Math.pow((satelliteStateB.getX() - satelliteStateC.getX()) / 1000, 2)
                        + Math.pow((satelliteStateB.getY() - satelliteStateC.getY()) / 1000, 2)
                        + Math.pow((satelliteStateB.getZ() - satelliteStateC.getZ()) / 1000, 2));

        OrbitalElements elementA = OrbitUtil.getKeplerianElements(tleA, absoluteDate), elementB = OrbitUtil.getKeplerianElements(tleB, absoluteDate), elementC = OrbitUtil.getKeplerianElements(tleC, absoluteDate);
        double phaseBC = (FastMath.toDegrees(elementB.getArgumentOfPerigee()) - FastMath.toDegrees(elementC.getArgumentOfPerigee())) * elementB.getSemiMajorAxis() / 1000;

        boolean formation = isSuccessSemiMajorAxis(elementA)
                && isSuccessSemiMajorAxis(elementB)
                && isSuccessSemiMajorAxis(elementC)
                && (distanceAB > 100 && distanceAB < 140)
                && (distanceAC > 80 && distanceAC < 120)
                && (distanceBC > 80 && distanceBC < 120)
                && phaseBC > 10;

        SateFormationVo sateFormationVo = sateFormationDto.transVo();
        sateFormationVo.setObitStatus((rad > 90 && rad < 270) ? "D" : "A");
        sateFormationVo.setDistanceAB(distanceAB);
        sateFormationVo.setDistanceAC(distanceAC);
        sateFormationVo.setDistanceBC(distanceBC);
        sateFormationVo.setPhaseBC(phaseBC);
        sateFormationVo.setFormation(formation);

        return sateFormationVo;
    }

    public Map<String, Long> pushEfSatelliteMap() {
        return JacksonUtil.jsonToMap(satBasicFeignService.customDictGet(SatCustomDictGlobalConstant.SATELLITE_LIST_8511).getInfo(), String.class, Long.class);
    }

    private boolean isSuccessSemiMajorAxis(OrbitalElements elements) {
        double calc = elements.getSemiMajorAxis() - 6378140;
        return calc > 550000 && calc < 560000;
    }


    public Map<Long, BTle> getLastNewTle(List<Long> satIdList) {
        return this.tleMapper.getLastNewTle(satIdList).stream().collect(Collectors.toMap(BTle::getSatelliteId, Function.identity()));
    }

    @Override
    public BTle getLastTleInTimeRange(Long satelliteId, LocalDateTime startTime, LocalDateTime endTime) {
        return this.tleMapper.getLastTleInTimeRange(satelliteId, startTime, endTime);
    }
}
