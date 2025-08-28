package com.ht.cloud.service.impl;

import cn.hutool.core.date.LocalDateTimeUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BVoyageGpsDataMapper;
import com.ht.cloud.model.dto.QueryDayTotalDto;
import com.ht.cloud.model.dto.ship.QueryAisTrack;
import com.ht.cloud.model.entity.BVoyageGpsData;
import com.ht.cloud.model.vo.ship.AisTrackVo;
import com.ht.cloud.model.vo.ship.ShipPointVo;
import com.ht.cloud.service.IBVoyageGpsDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Service
public class BVoyageGpsDataServiceImpl extends ServiceImpl<BVoyageGpsDataMapper, BVoyageGpsData> implements IBVoyageGpsDataService {

    @Autowired
    private BVoyageGpsDataMapper voyageGpsDataMapper;

    @Override
    public List<AisTrackVo> searchTrack(QueryAisTrack query) {
        return voyageGpsDataMapper.searchTrack(query);
    }

    @Override
    public List<ShipPointVo> dayTotal(QueryDayTotalDto queryDto) {
        queryDto.setSTime(LocalDateTimeUtil.beginOfDay(queryDto.getDate()));
        queryDto.setETime(LocalDateTimeUtil.endOfDay(queryDto.getDate()));
        return voyageGpsDataMapper.dayTotal(queryDto).stream().peek(ShipPointVo::splitInfo).collect(Collectors.toList());
    }
}
