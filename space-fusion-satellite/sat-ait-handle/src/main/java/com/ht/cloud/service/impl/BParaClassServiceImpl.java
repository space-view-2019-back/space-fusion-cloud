package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.cache.AitDynamicDataSourceCache;
import com.ht.cloud.config.RedisTelemetryTopicRegistrar;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BParaClass;
import com.ht.cloud.dao.mapper.BParaClassMapper;
import com.ht.cloud.model.entity.BParam;
import com.ht.cloud.service.IBParaClassService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.service.IBParamService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ht.cloud.util.ServiceUtil;

import java.util.*;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author wh
 * @since 2025-11-10
 */
@Slf4j
@Service
public class BParaClassServiceImpl extends ServiceImpl<BParaClassMapper, BParaClass> implements IBParaClassService {

    @Autowired
    private IBParamService paramService;

    @Autowired
    private RedisTelemetryTopicRegistrar redisTelemetryTopicRegistrar;

    @Override
    public void initParamClass(AitDynamicDataSourceCache aitDynamicDataSourceCache, String dsKey, List<Long> satelliteNumList) {
        Map<String, List<BParaClass>> saPackageGroups = aitDynamicDataSourceCache.executeDB(dsKey, () -> lambdaQuery()
                .list()).stream().collect(Collectors.groupingBy(item -> item.groupKey(dsKey)));

        saPackageGroups.forEach((key, vals) -> {
            log.info("{} 遥测包#{} 数量 为：{}", dsKey, key, vals.size());
            if (CollectionUtil.isNotEmpty(satelliteNumList)) {
                vals.forEach(item -> {
                    satelliteNumList.forEach(satelliteNum -> {
                        redisTelemetryTopicRegistrar.subscribeTelemetryPackageChannel(satelliteNum, item.getClassName());
                    });
                });
            }

        });

        Map<String, List<BParam>> satParamGroups = aitDynamicDataSourceCache.executeDB(dsKey, () -> paramService.lambdaQuery()
                        .list()).stream()
                .filter(item -> ServiceUtil.instance.getSatCodeMap().containsKey(item.getParentGuid()))
                .collect(Collectors.groupingBy(BParam::groupCode));
        satParamGroups.forEach((key, vals) -> {
//            log.info("{} 遥测参数#{} 数量 为：{}",dsKey,key,vals.size());
            if (ServiceUtil.instance.getPackageParamMap().containsKey(key)) {
                System.out.println("1");
            }
        });

        ServiceUtil.instance.getPackageParamMap().putAll(satParamGroups);
        ServiceUtil.instance.getSatellitePackageMap().putAll(saPackageGroups);
    }


}
