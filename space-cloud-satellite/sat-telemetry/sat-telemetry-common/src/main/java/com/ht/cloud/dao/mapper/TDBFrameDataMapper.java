package com.ht.cloud.dao.mapper;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.telemetry.QueryFrameTdPageDTO;
import com.ht.cloud.model.entity.BFrameData;
import com.ht.cloud.model.enums.TelemetryTypeEnum;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Set;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-03-26
 */
@DS("tdMaster")
public interface TDBFrameDataMapper {
    List<BFrameData> query(
            @Param("satelliteId") Long satelliteId,
            @Param("taskId") Long taskId,
            @Param("types") TelemetryTypeEnum[] types,
            @Param("startSatelliteTime") Long startSatelliteTime,
            @Param("endSatelliteTime") Long endSatelliteTime,
            @Param("startInsertTime") Long startInsertTime,
            @Param("endInsertTime") Long endInsertTime);

    Page<BFrameData> listPage(@Param("query") QueryFrameTdPageDTO query);

    List<BFrameData> queryByCost(@Param("satelliteId") Long satelliteId,
                                 @Param("taskIds") Set<Long> taskIds,
                                 @Param("type") TelemetryTypeEnum telemetryTypeEnum,
                                 @Param("startTime") Long startTime,
                                 @Param("endTime") Long endTime);

    BFrameData queryLatest(
            @Param("satelliteId") Long satelliteId,
            @Param("types") TelemetryTypeEnum[] types,
            @Param("t0") Long t0);

    @Update("CREATE TABLE IF NOT EXISTS b_frame_data_${satelliteId}_${type.type} " +
            "USING b_frame_data " +
            "TAGS (#{satelliteId}, #{type})")
    void createChildTable(@Param("satelliteId") Long satelliteId, @Param("type") TelemetryTypeEnum type);

    @Update("CREATE STABLE IF NOT EXISTS b_frame_data (" +
            "satellite_time TIMESTAMP, " +
            "data BINARY(1600), " +
            "seq INT, " +
            "valid BOOL, " +
            "insert_time TIMESTAMP, " +
            "task_id BIGINT" +
            ") TAGS (satellite_id BIGINT, type TINYINT)")
    void createSTable();

    @Select("DROP TABLE IF EXISTS b_frame_data_${satelliteId}_${type}")
    void dropTables(@Param("satelliteId") Long satelliteId, @Param("type") byte type);

    @Update("CREATE INDEX type_b_frame_data ON b_frame_data (type)")
    void createTypeIndex();
}
