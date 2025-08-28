package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.RSatelliteStationMapper;
import com.ht.cloud.model.bo.SatelliteStationBO;
import com.ht.cloud.model.entity.RSatelliteStation;
import com.ht.cloud.service.IRSatelliteStationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-09-18
 */
@Service
public class RSatelliteStationServiceImpl extends ServiceImpl<RSatelliteStationMapper, RSatelliteStation> implements IRSatelliteStationService {
    @Autowired
    private RSatelliteStationMapper satelliteStationMapper;

    @Override
    public List<SatelliteStationBO> getInfoBySatId(Long satelliteId) {
        List<SatelliteStationBO> list = satelliteStationMapper.getInfoBySatId(satelliteId);
        return list;
    }

    @Override
    public List<Long> getStationIds(Long satelliteId) {
        return satelliteStationMapper.getStationIds(satelliteId);
    }
}
