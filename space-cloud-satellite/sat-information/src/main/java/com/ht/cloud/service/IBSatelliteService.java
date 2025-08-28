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
 * @since 2020-06-18
 */
public interface IBSatelliteService extends IService<BSatellite> {

    /**
     * b_satellite表缓存 根据 satelliteId 获取对应的BSatellite的对象 如无缓存，走DB并添加缓存
     */
    BSatellite getEntityBySatelliteId(Long satelliteId);

    /**
     * b_satellite表缓存 根据 satelliteId 获取对应的BSatellite的对象 如无缓存，走DB并添加缓存
     */
//    BSatellite getEntityByCatalogNumber(String catalogNumber);

    /**
     * b_satellite表缓存 根据 enName 获取对应的BSatellite的对象 如无缓存，走DB并添加缓存
     */
    BSatellite getEntityByEnName(String enName);

    String getCommonBeforeExp(Long satelliteId);

    Map<String, BSatellite> getSatelliteAutoListHY();
}
