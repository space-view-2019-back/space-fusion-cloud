package com.ht.cloud.service.impl;

import cn.hutool.core.util.ObjectUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.constant.SatRedisGlobalConstant;
import com.ht.cloud.dao.mapper.BStationMapper;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.vo.StationDetailInfoVO;
import com.ht.cloud.model.vo.StationVO;
import com.ht.cloud.service.IBStationService;
import com.sf.core.service.IRedisService;
import com.sf.core.utils.JacksonUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-03-26
 */
@Slf4j
@Service
public class BStationServiceImpl extends ServiceImpl<BStationMapper, BStation> implements IBStationService {

    @Autowired
    private BStationMapper stationMapper;

    @Autowired
    private IRedisService redisService;

    @Override
    public List<StationVO> list(Long satelliteId) {
        return stationMapper.list(satelliteId);
    }

    @Override
    public BStation getStationByCache(String bitMark) {
        Object obj = redisService.hGet(SatRedisGlobalConstant.HASH_SMC_COMMON_STATION, bitMark);
        if (ObjectUtil.isEmpty(obj)) {
            BStation statcion = lambdaQuery().eq(BStation::getBitMark, bitMark).one();
            if (ObjectUtil.isEmpty(statcion)) {
                log.info("地面站标识未配置，请留意。。{}", bitMark);
                return new BStation();
            }
            redisService.hSet(SatRedisGlobalConstant.HASH_SMC_COMMON_STATION, bitMark, JacksonUtil.toJsonString(statcion));
            return statcion;
        }
        return JacksonUtil.parseObject(obj.toString(), BStation.class);
    }

    /**
     * 获取地面站支持的功能
     */
    @Override
    public List<StationDetailInfoVO> getStationDetailInfo(Long stationId) {
        return stationMapper.getStationDetailInfo(stationId);
    }

    @Override
    public BStation getStation(Long id) {
        Object obj = redisService.hGet(SatRedisGlobalConstant.HASH_SMC_COMMON_STATION, id.toString());
        if (ObjectUtil.isEmpty(obj)) {
            BStation statcion = getById(id);
            if (ObjectUtil.isEmpty(statcion)) {
                return new BStation();
            }
            redisService.hSet(SatRedisGlobalConstant.HASH_SMC_COMMON_STATION, id.toString(), JacksonUtil.toJsonString(statcion));
            return statcion;
        }
        return JacksonUtil.parseObject(obj.toString(), BStation.class);
    }
}
