package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BSatellite;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2022-03-29
 */
public interface IBSatelliteService extends IService<BSatellite> {

    List<BSatellite> getDataTransList();
}
