package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BProviderMapper;
import com.ht.cloud.model.entity.BProvider;
import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.vo.screen.ScreenProviderVo;
import com.ht.cloud.service.IBProviderService;
import com.ht.cloud.service.IBStationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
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

    @Override
    public List<ScreenProviderVo> getAuthProvider(List<Long> satelliteIdSet) {
        List<ScreenProviderVo> providerList = providerMapper.getAuthProvider(satelliteIdSet);
        if (CollectionUtil.isNotEmpty(providerList)) {
            Map<Long, List<BStation>> stationMap = stationService.lambdaQuery().in(BStation::getProviderId,
                            providerList.stream().map(ScreenProviderVo::getId).collect(Collectors.toList()))
                    .list().stream().collect(Collectors.groupingBy(BStation::getProviderId));
            providerList.forEach(item -> {
                item.setStationList(stationMap.getOrDefault(item.getId(), new ArrayList<>()));
                item.getStationList().sort(Comparator.comparing(BStation::getName));
            });
        }
        return providerList;
    }

}
