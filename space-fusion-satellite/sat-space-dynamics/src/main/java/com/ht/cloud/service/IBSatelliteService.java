package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.entity.BSatellite;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author LJH
 * @since 2021-04-30
 */
public interface IBSatelliteService extends IService<BSatellite> {

    SatelliteExpInfo getSatelliteExpInfo(Long satelliteId);

    Long getLastMeanOrbitId(Long satelliteId);
}
