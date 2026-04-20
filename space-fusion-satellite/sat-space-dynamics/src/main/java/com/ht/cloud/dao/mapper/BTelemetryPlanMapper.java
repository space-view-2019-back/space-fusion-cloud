package com.ht.cloud.dao.mapper;

import com.ht.cloud.model.entity.BStation;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;

/**
 * <p>
 *  Mapper 接口
 * </p>
 *
 * @author Wh
 * @since 2026-04-02
 */
public interface BTelemetryPlanMapper extends BaseMapper<BTelemetryPlan> {

    BStation getStation(@Param("stationId") Long stationId);
}
