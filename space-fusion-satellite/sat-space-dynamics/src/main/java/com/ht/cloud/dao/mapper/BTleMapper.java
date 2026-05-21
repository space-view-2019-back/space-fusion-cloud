package com.ht.cloud.dao.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ht.cloud.model.entity.BTle;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * <p>
 * Mapper 接口
 * </p>
 *
 * @author JiachengLai
 * @since 2022-09-02
 */
public interface BTleMapper extends BaseMapper<BTle> {

    List<BTle> getLastNewTle(@Param("satIdList") List<Long> satIdList);

    /**
     * 查询指定卫星在给定时间范围内 tle_time 最晚的一条 TLE。
     *
     * @param satelliteId 卫星ID
     * @param startTime   时间范围起点（含）
     * @param endTime     时间范围终点（含）
     * @return tle_time 最大的一条 TLE，若无则返回 null
     */
    BTle getLastTleInTimeRange(@Param("satelliteId") Long satelliteId,
                               @Param("startTime") LocalDateTime startTime,
                               @Param("endTime") LocalDateTime endTime);
}
