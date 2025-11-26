package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.dto.orbit.QuerySatelliteDegConfigDTO;
import com.ht.cloud.model.dto.orbit.SatelliteDegConfigDTO;
import com.ht.cloud.model.entity.BSatelliteDegConfig;
import com.ht.cloud.service.IBSatelliteDegConfigService;
import com.sf.core.model.bo.CommonResponse;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/**
 * @program: sat_manager
 * @description: Orekit Controller
 * @author: JiachengLai
 * @create: 2020-06-28
 **/

@Slf4j
@RestController
@RequestMapping("/raanConfig")
public class SatellteRaanConfigController {

    @Autowired
    private IBSatelliteDegConfigService satelliteDegConfigService;


    @RequestMapping("/save")
    public CommonResponse<?> query(@RequestBody @Valid SatelliteDegConfigDTO degConfigDTO) {
        satelliteDegConfigService.saveOrUpdate(degConfigDTO.transEty());
       return CommonResponse.success();
    }

    @RequestMapping("list")
    public CommonResponse<List<BSatelliteDegConfig>> list(@RequestBody @Valid QuerySatelliteDegConfigDTO elementDTO) {
        List<BSatelliteDegConfig> retList =
        satelliteDegConfigService.lambdaQuery()
                .in(CollectionUtil.isNotEmpty(elementDTO.getSatelliteIds()), BSatelliteDegConfig::getSatelliteId,elementDTO.getSatelliteIds())
                .eq(ObjectUtil.isNotNull(elementDTO.getRefSatelliteId()), BSatelliteDegConfig::getSatelliteId,elementDTO.getRefSatelliteId())
                .eq(ObjectUtil.isNotNull(elementDTO.getRefVirSatelliteId()), BSatelliteDegConfig::getSatelliteId,elementDTO.getRefVirSatelliteId())
                .list();
        retList.forEach(item->{
            item.setSatelliteName(CacheManager.satelliteIdToBSatelliteCache.get(item.getSatelliteId()).getCnName());
            if(ObjectUtil.isNotNull(item.getVirtualRefSatelliteId())){
                item.setVirtualRefSatelliteName(CacheManager.satelliteIdToBSatelliteCache.get(item.getVirtualRefSatelliteId()).getCnName());
            }
            if(ObjectUtil.isNotNull(item.getRefSatelliteId())){
                item.setRefSatelliteName(CacheManager.satelliteIdToBSatelliteCache.get(item.getRefSatelliteId()).getCnName());
            }
        });
        retList.sort(Comparator.comparing(BSatelliteDegConfig::getSatelliteName));
        return CommonResponse.success(retList);
    }


}
