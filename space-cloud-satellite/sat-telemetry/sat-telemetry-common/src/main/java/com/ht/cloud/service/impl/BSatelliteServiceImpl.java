package com.ht.cloud.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BSatelliteMapper;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.service.IBSatelliteService;
import com.ht.cloud.service.IDEnumerateService;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-22
 */
@Service
@DS("pgMaster")
public class BSatelliteServiceImpl extends ServiceImpl<BSatelliteMapper, BSatellite> implements IBSatelliteService {

    @Autowired
    private BSatelliteMapper satelliteMapper;

    @Autowired
    private IDEnumerateService enumerateService;

    @Override
    public List<BSatellite> queryAll() {
        return this.list();
    }

    @Override
    public Map<Long, String> pushHySatelliteMap() {
        return getPushSatelliteMap("SATELLITE_AUTO_LIST_HY");
    }

    @Override
    public Map<Long, String> pushEfSatelliteMap() {
        return getPushSatelliteMap("SATELLITE_LIST_8511");
    }

    private Map<Long, String> getPushSatelliteMap(String pushKey) {
        Map<String, Long> sateCfgMap = JacksonUtil.jsonToMap(enumerateService.getByLabel(pushKey).getValue(), String.class, Long.class);
        Map<Long, String> retMap = new HashMap<>();
        sateCfgMap.forEach((catalogNumber, sateId) -> {
            retMap.put(sateId, catalogNumber);
        });
        return retMap;
    }

    @Override
    public Map<Long, BSatellite> getSatelliteMap() {
        return lambdaQuery().select(BSatellite::getId, BSatellite::getCnName).eq(BSatellite::getStatus, Boolean.TRUE).list().stream().collect(Collectors.toMap(BSatellite::getId, e -> e));
    }
}
