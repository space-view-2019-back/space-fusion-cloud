package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.bo.CxwPushConfig;
import com.ht.cloud.model.bo.ais.AisExtractConfig;
import com.ht.cloud.model.entity.BSatellite;

import java.util.List;
import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiaChengLai
 * @since 2024-07-31
 */
public interface IBSatelliteService extends IService<BSatellite> {

    List<BSatellite> getAisSatelliteList();

    AisExtractConfig getAisExtractConfig(String fileName);

    boolean checkCxyPermission(Long satelliteId);

    CxwPushConfig getCxyPushConfig();

    void updateCxyPushConfig(CxwPushConfig pushDto);

    Map<Long, String> getSatelliteNameMap();
}
