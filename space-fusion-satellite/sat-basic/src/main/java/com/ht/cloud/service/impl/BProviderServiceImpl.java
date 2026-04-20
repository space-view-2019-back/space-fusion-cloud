package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProviderMapper;
import com.ht.cloud.model.dto.station.QueryStationFunctionDTO;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.RStationDetail;
import com.ht.cloud.model.vo.screen.ScreenProviderVo;
import com.ht.cloud.service.IBProviderService;
import com.ht.cloud.service.IBStationService;
import com.ht.cloud.service.IRStationDetailService;
import com.sf.core.utils.StrUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wh
 * @since 2021-06-21
 */
@Service
public class BProviderServiceImpl extends ServiceImpl<BProviderMapper, BProvider> implements IBProviderService {

    @Autowired
    private BProviderMapper providerMapper;

    @Autowired
    private IBStationService stationService;

    @Autowired
    private IRStationDetailService stationDetailService;

    @Override
    public List<ScreenProviderVo> getAuthProvider(QueryStationFunctionDTO querySatelliteDTO) {
        List<ScreenProviderVo> providerList = providerMapper.getAuthProvider(querySatelliteDTO);
        if (CollectionUtil.isNotEmpty(providerList)) {

            Map<Long, List<BStation>> stationMap = stationService.lambdaQuery()
                    .eq(BStation::getStatus, Boolean.TRUE)
                    .select(BStation::getProviderId, BStation::getName, BStation::getId, BStation::getLongitude,BStation::getLatitude,BStation::getAltitude)
                    .in(BStation::getProviderId,
                            providerList.stream().map(ScreenProviderVo::getId).collect(Collectors.toList
                                    ()))
                    .list().stream().collect(Collectors.groupingBy(BStation::getProviderId));
            Map<Long, List<RStationDetail>> stationDetailGroupDetail = new HashMap<>();

            if(StrUtil.isNotBlank(querySatelliteDTO.getFunctions())){
                stationDetailGroupDetail.putAll(
                stationDetailService.lambdaQuery()
                        .select(RStationDetail::getFrequencyChannel, RStationDetail::getFunction, RStationDetail::getStationId, RStationDetail::getMinElevation, RStationDetail::getMaxElevation)
                        .eq(RStationDetail::getStatus, Boolean.TRUE)
                        .like(StrUtil.isNotBlank(querySatelliteDTO.getFunctions()), RStationDetail::getFunction, querySatelliteDTO.getFunctions()).
                        list().stream().collect(Collectors.groupingBy(RStationDetail::getStationId))
                );
            }
            providerList.forEach(item -> {
                item.setStationList(stationMap.getOrDefault(item.getId(), new ArrayList<>()));
                item.getStationList().forEach(station->{
                    List<RStationDetail> detailList =  stationDetailGroupDetail.getOrDefault(station.getId(), new ArrayList<>());
                    if(CollectionUtil.isNotEmpty(detailList)){
                        RStationDetail detail =   detailList.getFirst();
                        station.setFunctionInfo(String.format("%s_%s(%s~%s)",detail.getFunction(),detail.getFrequencyChannel(),detail.getMinElevation(),detail.getMaxElevation()));
                        station.setTaskType(detail.getFunction());
                        station.setMinElevation(detail.getMinElevation());
                        station.setMaxElevation(detail.getMaxElevation());
                        station.setProviderName(item.getName());
                    }
                });
                if(StrUtil.isNotBlank(querySatelliteDTO.getFunctions())){
                    item.getStationList().removeIf(station->StrUtil.isBlank(station.getTaskType()));
                }
                item.getStationList().sort(Comparator.comparing(BStation::getName));
            });
        }
        return providerList;
    }

}
