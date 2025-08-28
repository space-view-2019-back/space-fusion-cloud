package com.wfms.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.wfms.constant.SystemGlobalConstant;
import com.wfms.dao.mapper.DEnumerateMapper;
import com.wfms.entity.DEnumerate;
import com.wfms.service.IDEnumerateService;
import com.sf.core.service.IRedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2022-11-07
 */
@Service
public class DEnumerateServiceImpl extends ServiceImpl<DEnumerateMapper, DEnumerate> implements IDEnumerateService {

    @Autowired
    private IRedisService redisService;

    @Override
    public String getValue(String labelName) {
//        Object redisObj = redisService.hGet(RedisGlobalConstant.HASH_WFMS_ENUMS, labelName);
//        if (ObjectUtil.isNotNull(redisObj)) {
//            return redisObj.toString();
//        }
        String dbVal = this.lambdaQuery().eq(DEnumerate::getStatus, 1).eq(DEnumerate::getLabel, labelName).last(SystemGlobalConstant.LAST_ONE).one().getValue();
//        redisService.hSet(RedisGlobalConstant.HASH_WFMS_ENUMS, labelName, dbVal);
        return dbVal;
    }
}
