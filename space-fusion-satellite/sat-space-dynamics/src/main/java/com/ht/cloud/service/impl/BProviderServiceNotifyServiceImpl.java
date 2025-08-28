package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProviderServiceNotifyMapper;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.model.vo.SateFormationVo;
import com.ht.cloud.service.IBProviderServiceNotifyService;
import com.ht.cloud.utils.SatHttpUtil;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-08-20
 */
@Service
public class BProviderServiceNotifyServiceImpl extends ServiceImpl<BProviderServiceNotifyMapper, BProviderServiceNotify> implements IBProviderServiceNotifyService {

    @Override
    public void pushSatelliteFormation(SateFormationVo sateFormationVo) {
        if (ObjUtil.isNull(sateFormationVo)) {
            return;
        }
        BProviderServiceNotify pushConfig = lambdaQuery().eq(com.ht.cloud.model.entity.BProviderServiceNotify::getProviderId, 99L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.SATELLITE_FORMATION_PUSH.getFunCode()).one();
        SatHttpUtil.execute(pushConfig, sateFormationVo, null);
    }
}
