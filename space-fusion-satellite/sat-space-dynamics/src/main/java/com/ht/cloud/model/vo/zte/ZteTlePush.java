package com.ht.cloud.model.vo.zte;

import com.ht.cloud.constant.SatCustomDictGlobalConstant;
import com.ht.cloud.model.entity.BProviderServiceNotify;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.enums.hy.HuanYuApiEnum;
import com.ht.cloud.service.IBProviderServiceNotifyService;
import com.ht.cloud.utils.SatHttpUtil;
import com.sf.api.feign.SatBasicFeignService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ZteTlePush {

    private BTle tle;

    public ZteTlePush( BTle tle) {
        this.tle = tle;
    }

    public void start() {
        String ztePushConfigEnum = SpringUtil.getBean(SatBasicFeignService.class).customDictGet(SatCustomDictGlobalConstant.ZTE_PUSH_CONFIG).getInfo();
        ZtePushConfig ztePushConfig = JacksonUtil.parseObject(ztePushConfigEnum, ZtePushConfig.class);
        if(!ztePushConfig.getSatId().equals(tle.getSatelliteId())){
            return;
        }
        log.info("开始推送TLE");
        BProviderServiceNotify serviceNotify =  SpringUtil.getBean(IBProviderServiceNotifyService.class).lambdaQuery().eq(BProviderServiceNotify::getProviderId, 996L)
                .eq(BProviderServiceNotify::getFunCode, HuanYuApiEnum.ZTE_TLE_PUSH.getFunCode()).one();
        SatHttpUtil.execute(serviceNotify, ZteTleDataVo.ety(tle.getTleTime(), ztePushConfig.getZteSatId(),tle.getTleLine1(), tle.getTleLine2()), null);
    }
}
