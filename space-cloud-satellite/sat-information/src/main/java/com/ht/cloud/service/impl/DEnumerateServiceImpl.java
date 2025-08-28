package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.RedisGlobalConstant;
import com.ht.cloud.dao.mapper.DEnumerateMapper;
import com.ht.cloud.model.entity.DEnumerate;
import com.ht.cloud.service.IDEnumerateService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.ObjectUtils;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-15
 */
@Service
public class DEnumerateServiceImpl extends ServiceImpl<DEnumerateMapper, DEnumerate> implements IDEnumerateService {

    @Resource
    private IRedisService redisService;

    @Override
    public DEnumerate getOneByLabel(String label) {
        return this.lambdaQuery().eq(DEnumerate::getLabel, label).one();
    }

    @Override
    public DEnumerate getEntityByCache(String label) {
        String redisKey = String.format(RedisGlobalConstant.HASH_SMC_INFORMATION_DENUMERATE_LABLE, label);
        Object redisObj = redisService.get(redisKey);
        if (ObjectUtils.isEmpty(redisObj)) {
            DEnumerate ety = this.lambdaQuery().eq(DEnumerate::getLabel, label).one();
            redisService.set(redisKey, JacksonUtil.toJsonString(ety));
            return ety;
        }
        return JacksonUtil.parseObject(redisObj.toString(), DEnumerate.class);
    }
}
