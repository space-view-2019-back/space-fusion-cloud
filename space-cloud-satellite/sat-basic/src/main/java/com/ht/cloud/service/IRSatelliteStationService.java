package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.SatelliteStationBO;
import com.ht.cloud.model.entity.RSatelliteStation;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-09-18
 */
public interface IRSatelliteStationService extends IService<RSatelliteStation> {
    List<SatelliteStationBO> getInfoBySatId(Long satelliteId);

    List<Long> getStationIds(Long satelliteId);
}
