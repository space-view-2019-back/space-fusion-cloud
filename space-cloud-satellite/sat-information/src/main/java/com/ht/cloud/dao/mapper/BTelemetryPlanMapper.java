package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BTelemetryPlan;
import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2020-09-28
 */
public interface BTelemetryPlanMapper extends BaseMapper<BTelemetryPlan> {

    void receiveFinish(BTelemetryPlan plan);


    @Results({
            @Result(column = "satellite_id", property = "satellite",
                    one = @One(select = "com.ht.cloud.dao.mapper.BSatelliteMapper.selectById")),
            @Result(column = "satellite_id", property = "satelliteId"),
            @Result(column = "caretaker_user_id", property = "caretakerUserId"),
            @Result(column = "caretaker_user_id", property = "caretakerUser",
                    one = @One(select = "com.ht.cloud.dao.mapper.SUserMapper.selectById")),
    })
    @Select("select b_telemetry_plan.*,b_station.provider_id from b_station inner join b_telemetry_plan  " +
            "on b_station.id = b_telemetry_plan.receive_station_id " +
            "and b_telemetry_plan.actual_start_time is null " +
            "and b_telemetry_plan.scheduled_start_time BETWEEN #{startTime} and #{endTime} ")
    List<BTelemetryPlan> queryStartTimeIsNullTelemetryPlan(@Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

}
