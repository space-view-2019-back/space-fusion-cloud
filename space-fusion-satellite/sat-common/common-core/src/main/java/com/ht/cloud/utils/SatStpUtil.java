package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryMenuSatelliteDTO;
import com.sf.core.constant.SfCoreRedisGlobalConstant;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;

import java.util.List;
import java.util.Objects;

public class SatStpUtil extends SpaceFusionStpUtil {

    private static IRedisService redisService;

    public static LoginUserAuthSatellite authedSatelliteIds(QueryMenuSatelliteDTO menuSatelliteDTO) {
        if(ObjectUtil.isNull(redisService)){
            redisService  = SpringUtil.getBean(IRedisService.class);
        }
        Object satObj =  redisService.hGet(String.format(SfCoreRedisGlobalConstant.HASH_SMC_SF_BASIC_USER_PERMISSION_SATELLITE, getLoginId()),menuSatelliteDTO.getMenuId().toString());
        LoginUserAuthSatellite loginUserSatellite = new LoginUserAuthSatellite(getLoginInfo());
        // 与卫星关联
        if (ObjectUtil.isNotNull(satObj)) {
            loginUserSatellite.getSatelliteIds().addAll(Objects.requireNonNull(JacksonUtil.jsonToList(satObj.toString(), Long.class)));
        }
        return loginUserSatellite;
    }


}
