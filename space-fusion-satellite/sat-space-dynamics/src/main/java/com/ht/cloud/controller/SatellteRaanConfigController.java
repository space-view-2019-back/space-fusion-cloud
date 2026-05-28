package com.ht.cloud.controller;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.CacheManager;
import com.ht.cloud.model.dto.orbit.QuerySatelliteDegConfigDTO;
import com.ht.cloud.model.dto.orbit.SatelliteDegConfigDTO;
import com.ht.cloud.model.dto.orbit.ToggleRaanEnableDTO;
import com.ht.cloud.model.entity.BSatelliteDegConfig;
import com.ht.cloud.service.IBSatelliteDegConfigService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.exception.InvalidParamException;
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

import org.springframework.dao.DuplicateKeyException;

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
    @SatPermission(apiDesc = "保存升交点赤经配置", satellite = false)
    @PostMapping("/save")
    public CommonResponse<?> save(@RequestBody @Valid SatelliteDegConfigDTO degConfigDTO) {
        if (Boolean.TRUE.equals(degConfigDTO.getEnableFlag())) {
            boolean exists = satelliteDegConfigService.lambdaQuery()
                    .eq(BSatelliteDegConfig::getSatelliteId, degConfigDTO.getSatelliteId())
                    .eq(BSatelliteDegConfig::isEnableFlag, true)
                    .ne(ObjectUtil.isNotNull(degConfigDTO.getId()), BSatelliteDegConfig::getId, degConfigDTO.getId())
                    .exists();
            if (exists) {
                return CommonResponse.validateFailed("该卫星已存在启用中的升交点赤经配置，每颗卫星只允许启用一条记录");
            }
        }
        try {
            satelliteDegConfigService.saveOrUpdate(degConfigDTO.transEty());
        } catch (DuplicateKeyException e) {
            log.error("保存升交点赤经配置时发生唯一键冲突, satelliteId={}", degConfigDTO.getSatelliteId(), e);
            throw new InvalidParamException("该卫星已存在已启用的升交点赤经配置，保存失败");
        }
        return CommonResponse.success();
    }

    /**
     * 切换升交点赤经配置启用状态
     */
    @Operation(summary = "切换升交点赤经配置启用状态", description = "启用或禁用指定的升交点赤经配置，同一颗卫星只允许启用一条配置")
    @SatPermission(apiDesc = "切换升交点赤经配置启用状态", satellite = false)
    @PostMapping("/toggleEnable")
    public CommonResponse<?> toggleEnable(@RequestBody @Valid ToggleRaanEnableDTO toggleDTO) {
        BSatelliteDegConfig config = satelliteDegConfigService.getById(toggleDTO.getId());
        if (ObjectUtil.isNull(config)) {
            return CommonResponse.validateFailed("配置记录不存在");
        }
        if (Boolean.TRUE.equals(toggleDTO.getEnableFlag())) {
            // 启用：检查同卫星下是否已存在其他启用的配置
            boolean exists = satelliteDegConfigService.lambdaQuery()
                    .eq(BSatelliteDegConfig::getSatelliteId, config.getSatelliteId())
                    .eq(BSatelliteDegConfig::isEnableFlag, true)
                    .ne(BSatelliteDegConfig::getId, toggleDTO.getId())
                    .exists();
            if (exists) {
                return CommonResponse.validateFailed("该卫星已存在启用中的升交点赤经配置，每颗卫星只允许启用一条记录");
            }
            try {
                satelliteDegConfigService.lambdaUpdate()
                        .set(BSatelliteDegConfig::isEnableFlag, true)
                        .eq(BSatelliteDegConfig::getId, toggleDTO.getId())
                        .update();
            } catch (DuplicateKeyException e) {
                log.error("保存升交点赤经配置时发生唯一键冲突, satelliteId={}", config.getSatelliteId(), e);
                throw new InvalidParamException("该卫星已存在已启用的升交点赤经配置，保存失败");
            }
        } else {
            // 禁用
            satelliteDegConfigService.lambdaUpdate()
                    .set(BSatelliteDegConfig::isEnableFlag, false)
                    .eq(BSatelliteDegConfig::getId, toggleDTO.getId())
                    .update();
        }
        return CommonResponse.success();
    }

    /**
     * 查询升交点赤经配置列表
     */
    @Operation(summary = "查询升交点赤经配置列表", description = "根据条件查询升交点赤经配置列表")
    @SatPermission(apiDesc = "查询升交点赤经配置列表", satellite = false)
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
