package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.telemetry.QueryFrameTdPageDTO;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import com.ht.cloud.model.enums.TimeTypeEnum;
import com.ht.cloud.model.vo.frame.ShowFrameVo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-01-13
 */
public interface ITDBFrameDataService {

    /**
     * 查询遥测帧数据
     */
    List<BFrameData> query(Long satelliteId, Long taskId,
                           TimeTypeEnum timeType, Boolean includeCanData,
                           LocalDateTime startTime, LocalDateTime endTime);

    List<BFrameData> queryByCost(Long satelliteId, Set<Long> taskIds, LocalDateTime startTime, LocalDateTime endTime);

    BFrameData queryLatestSatelliteTime(Long satelliteId, TelemetryTypeEnum[] typeEnums, LocalDateTime t0);

    /**
     * 执行批量保存操作，将指定的SQL语句执行入库操作。
     *
     * @param sql 要执行的SQL语句，用于批量保存数据
     * @throws Exception 如果执行过程中发生异常，则抛出Exception异常
     */
    void saveBatch(String sql) throws Exception;

    /**
     * 为指定的卫星ID集合创建分区表。
     *
     * @param satelliteIdList 要创建分区表的卫星ID集合
     */
    void partition(List<Long> satelliteIdList);

    /**
     * 为所有卫星ID集合创建分区表。
     */
    void partition();

    /**
     * 创建TDengine数据库的超级表。
     */
    void createSTable();

    void dropTables(Long satelliteId);

    Page<ShowFrameVo> listPage(QueryFrameTdPageDTO query);

    void createTypeIndex();
}
