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
@DS("tempTdMaster")
public interface TDTempBFrameDataMapper {
    BFrameData query(@Param("satelliteId") Long satelliteId);

    List<BFrameData> queryByTime(@Param("satelliteId") Long satelliteId,@Param("startTime") Long startTime, @Param("endTime") Long endTime);
}
