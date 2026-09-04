package com.ht.cloud.service;

import com.ht.cloud.model.vo.SatelliteDataAnalysisVO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 卫星数据分析服务
 * 统计各卫星数传量（b_data_transmission_task）与任务执行情况
 * （b_telemetry_plan / b_imaging_task / b_data_transmission_task），
 * 仅返回统计数据，不生成图片
 */
public interface ISatelliteDataAnalysisService {

    /**
     * 获取卫星服务商映射（d_custom_dict，卫星中文名 -> 服务商）
     */
    Map<String, String> getSatelliteProviderMapping();

    /**
     * 更新卫星服务商映射（d_custom_dict，卫星中文名 -> 服务商）
     */
    void updateSatelliteProviderMapping(Map<String, String> mapping);

    /**
     * 统计各卫星数传量，按时间粒度分组（数据仅返回，不生成图片）
     *
     * @param startTime     开始时间（含）
     * @param endTime       结束时间（含）
     * @param timeGrouping  时间粒度：D-按天 W-按周 M-按月
     * @param satelliteIds  卫星id列表，为空时统计全部卫星
     * @return 各卫星数传量序列
     */
    List<SatelliteDataAnalysisVO.SatelliteVolume> getDataVolume(LocalDateTime startTime, LocalDateTime endTime,
                                                                String timeGrouping, List<Long> satelliteIds);

    /**
     * 统计各卫星任务执行情况（测控/数传/载荷），含合计行
     *
     * @param startTime 开始时间（含）
     * @param endTime   结束时间（含）
     * @return 任务统计结果
     */
    SatelliteDataAnalysisVO.TaskStatisticsResult getTaskStatistics(LocalDateTime startTime, LocalDateTime endTime);
}
