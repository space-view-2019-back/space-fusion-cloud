package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.Constants;
import com.ht.cloud.model.bo.InsTotalBO;
import com.ht.cloud.model.bo.LoginUserAuthSatellite;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.dto.telemetry.QueryTelemetryListDto;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.entity.SDingTalkLog;
import com.ht.cloud.model.vo.screen.TelemetryInfoVo;
import com.ht.cloud.model.vo.telemetry.LastTelemetryPlanVO;
import com.ht.cloud.model.vo.telemetry.TelemetryVO;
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
    @Results({@Result(column = "caretaker_user_id", property = "caretakerUserId"),
            @Result(column = "caretaker_user_id", property = "caretakerUser",
                    one = @One(select = "com.ht.cloud.dao.mapper.SUserMapper.getUserInfoById")),
            @Result(column = "satellite_id", property = "satelliteId"),
            @Result(column = "satellite_id", property = "satellite",
                    one = @One(select = "com.ht.cloud.dao.mapper.BSatelliteMapper.selectById")),
            @Result(column = "receive_station_id", property = "receiveStationId"),
            @Result(column = "receive_station_id", property = "receiveStation",
                    one = @One(select = "com.ht.cloud.dao.mapper.BStationMapper.selectById"))})
    @Select("select * from b_telemetry_plan ${ew.customSqlSegment}")
    List<BTelemetryPlan> queryTelemetryPlan(@Param(Constants.WRAPPER) Wrapper<BTelemetryPlan> wrapper);

    void batchInsert(List<BTelemetryPlan> planList);

    @Select("select title,content,insert_time,id from s_ding_talk_log where satellite_id = #{plan.satelliteId} and insert_time  BETWEEN #{plan.actualStartTime}  and #{plan.actualEndTime} ")
    List<SDingTalkLog> getDingLog(@Param("plan") BTelemetryPlan telemetryPlan);

    @Select("SELECT tmp.type ,sum(tmp.count) as count from (" +
            " select (CASE WHEN task_type is null THEN 1 else task_type END) as type,count(1) as count FROM  r_telemetry_plan_instruction  " +
            "where telemetry_plan_id = #{id} group by task_type  " +
            ") tmp group by tmp.type")
    List<InsTotalBO> getInsTotal(@Param("id") Long id);

    List<TelemetryInfoVo> getScreenPlanList(@Param("query") LoginUserAuthSatellite satelliteListDTO, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    LastTelemetryPlanVO getLastTelemetryPlan(@Param("query") QuerySatelliteDTO satelliteDTO, @Param("startTime") LocalDateTime startTime, @Param("endTime") LocalDateTime endTime);

    List<TelemetryVO> telemetryList(@Param("query") QueryTelemetryListDto query);
}
