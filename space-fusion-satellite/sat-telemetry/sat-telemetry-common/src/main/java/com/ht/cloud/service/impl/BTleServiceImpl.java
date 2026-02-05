package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.BTleMapper;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.service.IBTleService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.DateUtil;
import com.sf.core.utils.JacksonUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author JiachengLai
 * @since 2023-02-08
 */
@Service
public class BTleServiceImpl extends ServiceImpl<BTleMapper, BTle> implements IBTleService {
    @Autowired
    private IRedisService redisService;

    /**
     * 获取离给定时间最近的两行数
     *
     * @param satelliteId 卫星id
     * @param time        给定时间
     */
    @Override
    public BTle getLatest(Long satelliteId, LocalDateTime time) {
        // 获取给定时间最近的整小时
        String formattedTime = DateUtil.format(time, "yyyy-MM-dd HH:00:00");
        /* 判断Redis是否存在最近时刻的TLE */
        BTle tle;
        Object latestTle = redisService.hGet(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_TLE_CACHE, formattedTime);
        if (ObjectUtil.isNull(latestTle)) {
            // Redis中不存在最近时刻TLE，从数据库中获取
            List<BTle> tles = this.lambdaQuery()
                    .eq(BTle::getSatelliteId, satelliteId)
                    .le(BTle::getTleTime, time)
                    .orderByDesc(BTle::getTleTime)
                    .last("limit 1 offset 0")
                    .list();
            if (CollectionUtil.isEmpty(tles)) {
                return null;
            }
            tle = tles.get(0);
            redisService.hSet(SatRedisGlobalConstant.HASH_SMC_TELEMETRY_TLE_CACHE, formattedTime, JacksonUtil.toJsonString(tle));
        } else {
            // Redis中存在最近时刻TLE，从Redis中获取
            tle = JacksonUtil.parseObject(latestTle.toString(), BTle.class);
        }
        return tle;
    }
}
