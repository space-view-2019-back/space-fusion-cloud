package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.dao.mapper.BSatelliteMapper;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.feign.SatBasicFeignService;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-05-09
 */
@Service
public class BSatelliteServiceImpl extends ServiceImpl<BSatelliteMapper, BSatellite> implements IBSatelliteService {

    @Autowired
    private SatBasicFeignService satBasicFeignService;

    @Override
    public Long getAssignSatellite(String satelliteCode) {
        return get8511SateCodeCfgMap().get(satelliteCode);
    }

    @Override
    public Map<String, Long> get8511SateCodeCfgMap() {
        return JacksonUtil.jsonToMap(satBasicFeignService.customDictGet(SatCustomDictGlobalConstant.SATELLITE_LIST_8511).getInfo(), String.class, Long.class);
    }

    @Override
    public Map<Long, String> get8511SateIdCfgMap() {
        Map<String, Long> sateCfgMap = get8511SateCodeCfgMap();
        Map<Long, String> retMap = new HashMap<>();
        sateCfgMap.forEach((catalogNumber, sateId) -> {
            retMap.put(sateId, catalogNumber);
        });
        return retMap;
    }
}
