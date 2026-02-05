package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.BSecretkeyMapper;
import com.ht.cloud.model.bo.SecretKey;
import com.ht.cloud.model.entity.BSecretkey;
import com.ht.cloud.model.enums.SecretKeyStatusEnum;
import com.ht.cloud.service.IBSecretkeyService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-07-26
 */
@Service
public class BSecretkeyServiceImpl extends ServiceImpl<BSecretkeyMapper, BSecretkey> implements IBSecretkeyService {

    @Autowired
    private IRedisService redisService;

    @Override
    public void validateChangeSecretKey(Long providerId, Long satelliteId) {
        if (providerId.intValue() != 3) {
            return;
        }
        Object obj = redisService.hGet(SatRedisGlobalConstant.HASH_SMC_INFORMATION_SECRET_KEY_PROVIDER_ID, providerId.toString());
        if (null == obj) {
            changeSecretKey(providerId);
            return;
        }
        SecretKey cacheKey = JacksonUtil.parseObject(obj.toString(), SecretKey.class);
        if (null == cacheKey) {
            return;
        }
        if (SecretKeyStatusEnum.WAIT_REPLACE.getStatus().equals(cacheKey.getStatus())) {
            cacheKey.getSatIdList().remove(satelliteId);
            /*供应商下所有的卫星，没有正在进行遥测的*/
            if (CollectionUtil.isEmpty(cacheKey.getSatIdList())) {
                changeSecretKey(providerId);
                return;
            }
            /*仍然还有进行遥测的卫星，等待其他卫星结束遥测*/
            redisService.hSet(SatRedisGlobalConstant.HASH_SMC_INFORMATION_SECRET_KEY_PROVIDER_ID, providerId.toString(), JacksonUtil.toJsonString(cacheKey));
        }
    }

    @Override
    public void changeSecretKey(Long providerId) {
        LocalDateTime end = LocalDateTime.now();
        LocalDateTime start = end.minusDays(1);
        BSecretkey dbKey = lambdaQuery().eq(BSecretkey::getProviderId, providerId).between(BSecretkey::getEffectiveTime, start, end).eq(BSecretkey::getIsEffect, true).one();
        String key = "11111111";
        if (null != dbKey) {
            key = dbKey.getSecretkey();
        }
        SecretKey secKey = new SecretKey(key);
        redisService.hSet(SatRedisGlobalConstant.HASH_SMC_INFORMATION_SECRET_KEY_PROVIDER_ID, providerId.toString(), JacksonUtil.toJsonString(secKey));
    }
}
