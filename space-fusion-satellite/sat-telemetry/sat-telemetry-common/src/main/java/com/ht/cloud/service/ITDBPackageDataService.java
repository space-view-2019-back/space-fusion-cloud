package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.packages.QueryPackagePageDTO;
import com.ht.cloud.model.entity.BPackageData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.packages.ShowPackageVo;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2023-06-01
 */
public interface ITDBPackageDataService {
    /**
     * 查询遥测包数据
     *
     * @param packageIds                 查询的遥测包id
     * @param timeType                   查询时间类型
     * @param dataTypes                  数据类型
     * @param showErrorSatelliteTimeData 是否显示星时错误数据
     * @param startTime                  查询开始时间
     * @param endTime                    查询结束时间
     */
    Set<BPackageData> query(Long[] packageIds,
                            TimeTypeEnum timeType, TelemetryTypeEnum[] dataTypes, Boolean showErrorSatelliteTimeData,
                            LocalDateTime startTime, LocalDateTime endTime);

    Page<ShowPackageVo> listPage(QueryPackagePageDTO query);

    /**
     * 执行批量保存操作，将指定的SQL语句执行入库操作。
     *
     * @param sql 要执行的SQL语句，用于批量保存数据
     * @throws Exception 如果执行过程中发生异常，则抛出Exception异常
     */
    void saveBatch(String sql) throws Exception;

    /**
     * 创建TDengine数据库的超级表。
     */
    void createSTable();

    /**
     * 为指定的包ID集合创建分区表。
     *
     * @param packageIds 要创建分区表的包ID集合
     */
    void partition(Set<Long> packageIds);

    /**
     * 删除指定包ID的所有分区表。
     *
     * @param packageId 要删除分区表的包ID
     */
    void dropTables(Long packageId);

    long count(Long satelliteId);

    void createTypeIndex();
}
