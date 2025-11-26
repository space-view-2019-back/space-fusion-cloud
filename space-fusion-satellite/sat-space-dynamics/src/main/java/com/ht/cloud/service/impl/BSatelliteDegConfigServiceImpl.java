package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSatelliteDegConfigMapper;
import com.ht.cloud.model.entity.BSatelliteDegConfig;
import com.ht.cloud.service.IBSatelliteDegConfigService;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
@Service
public class BSatelliteDegConfigServiceImpl extends ServiceImpl<BSatelliteDegConfigMapper, BSatelliteDegConfig> implements IBSatelliteDegConfigService {

    @Override
    public List<BSatelliteDegConfig> getEnableCfgList() {
        return lambdaQuery().eq(BSatelliteDegConfig::isEnableFlag,Boolean.TRUE).list();
    }
}
