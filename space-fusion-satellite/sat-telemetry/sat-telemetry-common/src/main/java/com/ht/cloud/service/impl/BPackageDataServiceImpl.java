package com.ht.cloud.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import cn.hutool.core.util.ObjectUtil;
import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BPackageDataMapper;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.service.IBPackageDataService;
import com.ht.cloud.service.IBPackageService;
import com.sf.core.exception.InvalidParamException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wang
 * @since 2023-03-17
 */
@Slf4j
@Service
@DS("pgMaster")
public class BPackageDataServiceImpl extends ServiceImpl<BPackageDataMapper, BPackageData> implements IBPackageDataService {

    @Autowired
    private BPackageDataMapper packageDataMapper;

    @Autowired
    private IBPackageService packageService;

    @Override
    public List<BPackageData> query(Long[] packageIds, TimeTypeEnum timeType, TelemetryTypeEnum[] dataTypes, LocalDateTime startTime, LocalDateTime endTime) {
        switch (timeType) {
            case SATELLITE_TIME -> {
                return this.lambdaQuery()
                        .in(BPackageData::getPackageId, (Object[]) packageIds)
                        .in(BPackageData::getType, (Object[]) dataTypes)
                        .between(BPackageData::getSatelliteTime, startTime, endTime)
                        .list();
            }
            case INSERT_TIME -> {
                return this.lambdaQuery()
                        .in(BPackageData::getPackageId, (Object[]) packageIds)
                        .in(BPackageData::getType, (Object[]) dataTypes)
                        .between(BPackageData::getInsertTime, startTime, endTime)
                        .list();
            }
        }
       throw new InvalidParamException(MessageFormat.format("不支持的timeType：[{0}]", timeType));
    }

    @Override
    public void createChildTable(Long satelliteId) {
      List<BPackage> packageList =  packageService.lambdaQuery().select(BPackage::getId).eq(ObjectUtil.isNotNull(satelliteId), BPackage::getSatelliteId,satelliteId).list();
      if(CollectionUtil.isNotEmpty(packageList)){
          AtomicInteger packageCount = new AtomicInteger(packageList.size());
          log.error("待创建子表{}",packageList.size());
          packageList .forEach(item->{
              log.info("{} #创建子表 {} ",packageCount.getAndIncrement(),item.getId());
              packageDataMapper.createChildTable(item.getId());
          });
      }

    }

    @Override
    public void clearChildTable(Long satelliteId) {
        List<BPackage> packageList =  packageService.lambdaQuery().select(BPackage::getId).eq(ObjectUtil.isNotNull(satelliteId), BPackage::getSatelliteId,satelliteId).list();
        if(CollectionUtil.isNotEmpty(packageList)){
            AtomicInteger packageCount = new AtomicInteger(packageList.size());
            log.error("待移除子表{}",packageList.size());
            packageList .forEach(item->{
                log.info("{} #移除子表 {} ",packageCount.getAndIncrement(),item.getId());
                packageDataMapper.createChildTable(item.getId());
            });
        }

    }
}
