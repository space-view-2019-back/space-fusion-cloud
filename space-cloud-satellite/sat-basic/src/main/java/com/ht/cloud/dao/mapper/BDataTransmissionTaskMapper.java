package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ht.cloud.model.dto.task.QueryDataTransDto;
import com.ht.cloud.model.entity.BDataTransmissionTask;
import org.apache.ibatis.annotations.*;

import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2021-08-31
 */
public interface BDataTransmissionTaskMapper extends BaseMapper<BDataTransmissionTask> {

    @Results({
            /* 关联查询任务卫星 */
            @Result(column = "satellite_id", property = "satelliteId"),
            @Result(column = "satellite_id", property = "satellite",
                    one = @One(select = "com.ht.cloud.dao.mapper.BSatelliteMapper.selectById")),
            /* 关联查询地面站 */
            @Result(column = "station_id", property = "stationId"),
            @Result(column = "station_id", property = "station",
                    one = @One(select = "com.ht.cloud.dao.mapper.BStationMapper.selectById")),
            /* 关联查询测控圈次 */
            @Result(column = "telemetry_plan_id", property = "telemetryPlanId"),
            @Result(column = "telemetry_plan_id", property = "telemetryPlan",
                    one = @One(select = "com.ht.cloud.dao.mapper.BTelemetryPlanMapper.selectById"))
    })
    @Select("select * from b_data_transmission_task ${ew.customSqlSegment}")
    IPage<BDataTransmissionTask> listPaging(Page<BDataTransmissionTask> page, @Param(Constants.WRAPPER) LambdaQueryWrapper<BDataTransmissionTask> wrapper);

    @Results({
            /* 关联查询任务卫星 */
            @Result(column = "satellite_id", property = "satelliteId"),
            @Result(column = "satellite_id", property = "satellite",
                    one = @One(select = "com.ht.cloud.dao.mapper.BSatelliteMapper.selectById")),
            /* 关联查询地面站 */
            @Result(column = "station_id", property = "stationId"),
            @Result(column = "station_id", property = "station",
                    one = @One(select = "com.ht.cloud.dao.mapper.BStationMapper.selectById")),
            /* 关联查询用户 */
            @Result(column = "caretaker_user_id", property = "caretakerUserId"),
            @Result(column = "caretaker_user_id", property = "caretakerUser",
                    one = @One(select = "com.ht.cloud.dao.mapper.SUserMapper.getUserInfoById")),
            /* 关联查询测控圈次 */
            @Result(column = "telemetry_plan_id", property = "telemetryPlanId"),
            @Result(column = "telemetry_plan_id", property = "telemetryPlan", one = @One(
                    select = "com.ht.cloud.dao.mapper.BTelemetryPlanMapper.selectById"))})
    @Select("select * from b_data_transmission_task ${ew.customSqlSegment}")
    List<BDataTransmissionTask> queryTelemetryPlan(@Param(Constants.WRAPPER) Wrapper<BDataTransmissionTask> queryWrapper);

    void batchInsert(List<BDataTransmissionTask> dataList);

    @Select("<script> select * from b_data_transmission_task where  satellite_id in " +
            "<foreach collection='query.satelliteIdList' item='id' open='(' separator=',' close=')'>" +
            " #{id}" +
            "</foreach> " +
            " and scheduled_start_time between #{query.startTime} and #{query.endTime}" +
            " order by scheduled_start_time desc" +
            "</script>")
    Page<BDataTransmissionTask> listPageByYjz(@Param("query") QueryDataTransDto queryDto);
}
