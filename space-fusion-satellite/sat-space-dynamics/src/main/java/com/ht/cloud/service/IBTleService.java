package com.ht.cloud.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.ht.cloud.model.dto.QuerySateFormationDto;
import com.ht.cloud.model.entity.BTle;
import com.ht.cloud.model.vo.SateFormationVo;

import java.time.LocalDateTime;

/**
 * <p>
 * 服务类
 * </p>
 *
 * @author JiachengLai
 * @since 2022-09-02
 */
public interface IBTleService extends IService<BTle> {

    SateFormationVo sateFormation(QuerySateFormationDto sateFormationDto);

    /**
     * 查询指定卫星在给定时间范围内 tle_time 最晚的一条 TLE。
     *
     * @param satelliteId 卫星ID
     * @param startTime   时间范围起点（含）
     * @param endTime     时间范围终点（含）
     * @return tle_time 最大的一条 TLE，若无则返回 null
     */
    BTle getLastTleInTimeRange(Long satelliteId, LocalDateTime startTime, LocalDateTime endTime);
}
