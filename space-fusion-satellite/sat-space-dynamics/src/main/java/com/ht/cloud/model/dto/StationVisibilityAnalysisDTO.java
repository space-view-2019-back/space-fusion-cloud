package com.ht.cloud.model.dto;

import com.ht.cloud.model.entity.BStation;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @program: sat-manager-cloud
 * @description: 地面站可见性分析DTO
 * @author: JiachengLai
 * @create: 2024-02-07
 **/
@Data
public class StationVisibilityAnalysisDTO {
    /**
     * 卫星id
     */
    @NotNull
    private Long satelliteId;

    /**
     * 可见性分析地面站
     */
    private List<BStation> stations;

    /**
     * 可见性分析开始时间
     */
    private LocalDateTime startTime;

    /**
     * 可见性分析结束时间
     */
    private LocalDateTime endTime;
}
