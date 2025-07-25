package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BSatellite;

import java.util.Map;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-05-09
 */
public interface IBSatelliteService extends IService<BSatellite> {

    Long getAssignSatellite(String satelliteCode);

    Map<String, Long> get8511SateCodeCfgMap();

    Map<Long, String> get8511SateIdCfgMap();
}
