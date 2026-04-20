package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSatelliteMapper;
import com.ht.cloud.model.bo.satellite.SatelliteExpInfo;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBSatelliteService;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author LJH
 * @since 2021-04-30
 */
@Service
public class BSatelliteServiceImpl extends ServiceImpl<BSatelliteMapper, BSatellite> implements IBSatelliteService {

    @Override
    public SatelliteExpInfo getSatelliteExpInfo(Long satelliteId){
        BSatellite satellite =  lambdaQuery().eq(BSatellite::getId,satelliteId).select(BSatellite::getExpInfo).one();
        return satellite.transExpInf();
    }

    @Override
    public Long getLastMeanOrbitId(Long satelliteId){
        return lambdaQuery().eq(BSatellite::getId,satelliteId).select(BSatellite::getLastMeanOrbitId).one().getLastMeanOrbitId();
    }

}
