package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.vo.SateFormationVo;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wh
 * @since 2024-08-20
 */
public interface IBProviderServiceNotifyService extends IService<BProviderServiceNotify> {

    void pushSatelliteFormation(SateFormationVo sateFormationVo);
}
