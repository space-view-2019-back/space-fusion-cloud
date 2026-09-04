package com.ht.cloud.controller;

import com.ht.cloud.model.dto.DataVolumeQueryDTO;
import com.ht.cloud.model.dto.TaskStatisticsQueryDTO;
import com.ht.cloud.model.vo.SatelliteDataAnalysisVO;
import com.ht.cloud.service.ISatelliteDataAnalysisService;
import com.sf.core.annotation.SatPermission;
import com.sf.core.model.bo.CommonResponse;
import com.sf.core.utils.StrUtil;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 卫星数据分析接口
 * 统计各卫星数传量与任务执行情况，仅返回数据（由前端绘图），
 * 以及卫星代号映射（b_satellite）、服务商映射配置（d_custom_dict）的查询与修改
 */
@Slf4j
@Tag(name = "satelliteDataAnalysisController", description = "卫星数据分析相关的接口，包括数传量统计、任务统计、卫星映射配置管理等功能")
@RestController
@RequestMapping("/satelliteDataAnalysis")
@SatPermission(apiDesc = "卫星数据分析")
public class SatelliteDataAnalysisController {

    @Autowired
    private ISatelliteDataAnalysisService satelliteDataAnalysisService;

    /**
     * 各卫星数传量统计（按天/周/月分组），前端据此绘制折线图
     */
    @PostMapping("/dataVolume")
    @SatPermission(apiDesc = "卫星数传量统计")
    public CommonResponse<List<SatelliteDataAnalysisVO.SatelliteVolume>> dataVolume(@RequestBody DataVolumeQueryDTO dto) {
        if (dto.getStartTime() == null || dto.getEndTime() == null) {
            return CommonResponse.error("startTime和endTime不能为空，格式yyyy-MM-dd HH:mm:ss");
        }
        try {
            // 未传时间粒度时默认按天
            String timeGrouping = StrUtil.isBlank(dto.getTimeGrouping()) ? "D" : dto.getTimeGrouping();
            return CommonResponse.success(satelliteDataAnalysisService.getDataVolume(
                    dto.getStartTime(), dto.getEndTime(), timeGrouping, dto.getSatelliteIds()));
        } catch (Exception e) {
            log.error("统计卫星数传量出错: {}", e.getMessage(), e);
            return CommonResponse.error("统计卫星数传量出错: " + e.getMessage());
        }
    }

    /**
     * 各卫星任务统计（测控/数传/载荷），含合计行
     */
    @PostMapping("/taskStatistics")
    @SatPermission(apiDesc = "卫星任务统计")
    public CommonResponse<SatelliteDataAnalysisVO.TaskStatisticsResult> taskStatistics(@RequestBody TaskStatisticsQueryDTO dto) {
        if (dto.getStartTime() == null || dto.getEndTime() == null) {
            return CommonResponse.error("startTime和endTime不能为空，格式yyyy-MM-dd HH:mm:ss");
        }
        try {
            return CommonResponse.success(satelliteDataAnalysisService.getTaskStatistics(
                    dto.getStartTime(), dto.getEndTime()));
        } catch (Exception e) {
            log.error("统计卫星任务出错: {}", e.getMessage(), e);
            return CommonResponse.error("统计卫星任务出错: " + e.getMessage());
        }
    }

    /**
     * 获取卫星服务商映射（卫星中文名 -> 服务商）
     */
    @PostMapping("/getSatelliteProviderMapping")
    @SatPermission(apiDesc = "获取卫星服务商映射")
    public CommonResponse<Map<String, String>> getSatelliteProviderMapping() {
        return CommonResponse.success(satelliteDataAnalysisService.getSatelliteProviderMapping());
    }

    /**
     * 更新卫星服务商映射（卫星中文名 -> 服务商）
     */
    @PostMapping("/updateSatelliteProviderMapping")
    @SatPermission(apiDesc = "更新卫星服务商映射")
    public CommonResponse<Map<String, String>> updateSatelliteProviderMapping(@RequestBody Map<String, String> mapping) {
        satelliteDataAnalysisService.updateSatelliteProviderMapping(mapping);
        return CommonResponse.success(satelliteDataAnalysisService.getSatelliteProviderMapping());
    }
}
