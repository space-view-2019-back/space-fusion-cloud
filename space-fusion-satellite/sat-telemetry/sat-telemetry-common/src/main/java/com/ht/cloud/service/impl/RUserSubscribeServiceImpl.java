package com.ht.cloud.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.RUserSubscribeMapper;
import com.ht.cloud.model.entity.RUserSubscribe;
import com.ht.cloud.service.IRUserSubscribeService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author LJH
 * @since 2021-04-13
 */
@Service
public class RUserSubscribeServiceImpl extends ServiceImpl<RUserSubscribeMapper, RUserSubscribe> implements IRUserSubscribeService {

    @Autowired
    private IRedisService redisService;

    @Autowired
    private RUserSubscribeMapper userSubscribeMapper;

    @Override
    public void initUserParamCache() {
        Map<String, String> userParamMap = new HashMap<>();
        queryAllUserParamList().stream().collect(Collectors.groupingBy(RUserSubscribe::getParamId))
                .forEach((paramId, userParams) -> {
                    userParamMap.put(String.valueOf(paramId), JacksonUtil.toJsonString(userParams));
                });
        redisService.hSetAll(SatRedisGlobalConstant.HASH_SMC_HEALTHMONITOR_USERPARAM_ID, userParamMap);
    }

    @Override
    public List<RUserSubscribe> queryAllUserParamList() {
        return userSubscribeMapper.queryAllUserParamList();
    }
}
