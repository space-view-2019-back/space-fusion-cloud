package com.ht.cloud.service.impl;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.ht.cloud.dao.mapper.BPackageDataMapper;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.service.IBPackageDataService;
import com.sf.core.exception.InvalidParamException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author wang
 * @since 2023-03-17
 */
@Service
@DS("pgMaster")
public class BPackageDataServiceImpl extends ServiceImpl<BPackageDataMapper, BPackageData> implements IBPackageDataService {

    @Autowired
    private BPackageDataMapper packageDataMapper;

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
}
