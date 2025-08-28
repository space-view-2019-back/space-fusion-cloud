package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.RUserSatellite;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-29
 */
public interface IRUserSatelliteService extends IService<RUserSatellite> {

    List<Long> querySatelliteIds(Long userId);
}
