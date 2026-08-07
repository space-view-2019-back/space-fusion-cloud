package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.entity.BPackage;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author wang
 * @since 2023-03-17
 */
public interface IBPackageDataService extends IService<BPackageData> {
    /**
     * 查询遥测包数据
     *
     * @param packageIds 查询的遥测包id
     * @param timeType   查询时间类型
     * @param dataTypes  数据类型
     * @param startTime  查询开始时间
     * @param endTime    查询结束时间
     */
    List<BPackageData> query(Long[] packageIds,
                             TimeTypeEnum timeType, TelemetryTypeEnum[] dataTypes,
                             LocalDateTime startTime, LocalDateTime endTime);

    void createChildTable(List<BPackage> packageList);

    void clearChildTable(List<BPackage> packageList);
}
