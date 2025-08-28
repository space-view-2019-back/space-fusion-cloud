package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BProviderFrameConfig;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-05-24
 */
public interface IBProviderFrameConfigService extends IService<BProviderFrameConfig> {

    List<BProviderFrameConfig> getConfig(BProvider provider);

}
