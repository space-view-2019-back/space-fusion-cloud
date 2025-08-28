package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.vo.screen.ScreenProviderVo;

import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2021-06-21
 */
public interface IBProviderService extends IService<BProvider> {

    List<ScreenProviderVo> getAuthProvider(List<Long> satelliteIdSet);
}
