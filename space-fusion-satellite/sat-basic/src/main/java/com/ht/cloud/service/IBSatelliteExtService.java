package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BSatelliteExt;

import java.util.List;

/**
 * <p>
 * 卫星扩展表 服务类
 * </p>
 *
 * @author Wh
 * @since 2026-07-17
 */
public interface IBSatelliteExtService extends IService<BSatelliteExt> {

    /**
     * 按 satellite_id 列表 + type 批量查询卫星扩展配置
     *
     * @param satelliteIds 卫星id列表
     * @param type         扩展配置类型
     * @return 配置列表
     */
    List<BSatelliteExt> listBySatelliteIdsAndType(List<Long> satelliteIds, String type);
}
