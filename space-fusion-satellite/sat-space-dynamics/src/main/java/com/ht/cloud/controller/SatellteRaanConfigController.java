package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.dto.orbit.QuerySatelliteDegConfigDTO;
import com.ht.cloud.model.dto.orbit.SatelliteDegConfigDTO;
import com.ht.cloud.model.entity.BSatelliteDegConfig;
import com.ht.cloud.service.IBSatelliteDegConfigService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/**
 * 升交点赤经配置
 */
@Tag(name = "satellteRaanConfigController", description = "升交点赤经配置相关的接口，包括保存和查询配置功能")
@SatPermission(apiDesc = "升交点赤经配置", satellite = true)
@Slf4j
@RestController
@RequestMapping("/raanConfig")
public class SatellteRaanConfigController {

    @Autowired
    private IBSatelliteDegConfigService satelliteDegConfigService;


    /**
     * 保存升交点赤经配置
     */
    @Operation(summary = "保存升交点赤经配置", description = "保存或更新卫星的升交点赤经配置")
    @SatPermission(apiDesc = "保存升交点赤经配置", satellite = true)
    @PostMapping("/save")
    public CommonResponse<?> query(@RequestBody @Valid SatelliteDegConfigDTO degConfigDTO) {
        satelliteDegConfigService.saveOrUpdate(degConfigDTO.transEty());
       return CommonResponse.success();
    }

    /**
     * 查询升交点赤经配置列表
     */
    @Operation(summary = "查询升交点赤经配置列表", description = "根据条件查询升交点赤经配置列表")
    @SatPermission(apiDesc = "查询升交点赤经配置列表", satellite = true)
    @PostMapping("list")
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
