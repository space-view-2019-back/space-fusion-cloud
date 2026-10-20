package com.ht.cloud.service;

import com.ht.cloud.model.bo.formation.OrbitalFormationParamCfg;
import com.ht.cloud.model.dto.formation.CalcMeanOrbitDTO;
import com.ht.cloud.model.dto.formation.CalcVirtualMeanOrbitDTO;
import com.ht.cloud.model.dto.formation.SatelliteGnssData;
import com.ht.cloud.model.entity.BAlnesMeanOrbit;
import com.baomidou.mybatisplus.extension.service.IService;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 卫星轨道参数表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-03-31
 */
public interface IBAlnesMeanOrbitService extends IService<BAlnesMeanOrbit> {

    List<BAlnesMeanOrbit> getLastData(List<Long> basicSatelliteIds);

    /**
     * 查询该星指定星上时间之前最近一条平根，即“上一圈”平根
     *
     * @param satelliteId 卫星ID
     * @param satelliteAt 当前圈次的星上时间
     * @return 上一圈平根，没有则返回 null
     */
    BAlnesMeanOrbit getLastMeanOrbitBefore(Long satelliteId, LocalDateTime satelliteAt);

    BAlnesMeanOrbit calcMeanOrbit(CalcMeanOrbitDTO calcMeanOrbitDTO, OrbitalFormationParamCfg formationParamCfg,boolean saveMeanOrbit);

    BAlnesMeanOrbit calcVirtualMeanOrbit(CalcVirtualMeanOrbitDTO calcMeanOrbitDTO, OrbitalFormationParamCfg formationParamCfg);

    BAlnesMeanOrbit calcMeanOrbit(List<SatelliteGnssData> gnssDataList, Long satelliteId, LocalDateTime satelliteAt, boolean saveMeanOrbit);
}
