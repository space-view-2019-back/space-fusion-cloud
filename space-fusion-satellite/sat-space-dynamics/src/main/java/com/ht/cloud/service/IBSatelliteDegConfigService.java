package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BSatelliteDegConfig;

import java.util.List;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author Wh
 * @since 2025-04-27
 */
public interface IBSatelliteDegConfigService extends IService<BSatelliteDegConfig> {

    List<BSatelliteDegConfig> getEnableCfgList();
}
