package com.ht.cloud.utils;

import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import com.sf.core.utils.SpringUtil;
import com.sf.core.utils.auth.SpaceFusionStpUtil;

public class SatStpUtil extends SpaceFusionStpUtil {

    public static LoginUserAuthSatellite authedSatelliteIds(Long menuId, Long satelliteId) {
        LoginUserAuthSatellite loginUserSatellite = new LoginUserAuthSatellite(getLoginInfo());
        if (!loginUserSatellite.isCommonUser()) {
            if (ObjectUtil.isNotNull(satelliteId)) {
                loginUserSatellite.getSatelliteIds().add(satelliteId);
            }
        } else {
            if (ObjectUtil.isNull(satelliteId)) {
                Object satObj = SpringUtil.getBean(IRedisService.class).hGet(
                        RedisGlobalConstant.HASH_SMC_BASIC_USER_PERMISSION_SATELLITE + getLoginId(), menuId.toString());
                // 与卫星关联
                if (ObjectUtil.isNotNull(satObj)) {
                    loginUserSatellite.getSatelliteIds().addAll(JacksonUtil.jsonToList(satObj.toString(), Long.class));
                }
            } else {
                loginUserSatellite.getSatelliteIds().add(satelliteId);
            }
        }
        return loginUserSatellite;
    }

    public static LoginUserAuthSatellite authedSatelliteIds(QueryAnySatelliteDTO anySatelliteDTO) {
        return authedSatelliteIds(anySatelliteDTO.getMenuId(), anySatelliteDTO.getSatelliteId());
    }

}
