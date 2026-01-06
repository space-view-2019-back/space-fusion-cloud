package com.ht.cloud.model.dto;

import com.ht.cloud.model.entity.BStation;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "地面站可见性分析请求参数")
@Data
public class StationVisibilityAnalysisDTO {
    @Schema(description = "卫星ID", required = true, example = "1")
    /**
     * 卫星id
     */
    @NotNull
    private Long satelliteId;

    @Schema(description = "可见性分析地面站列表")
    /**
     * 可见性分析地面站
     */
    private List<BStation> stations;

    @Schema(description = "可见性分析开始时间", example = "2024-01-01 00:00:00")
    /**
     * 可见性分析开始时间
     */
    private LocalDateTime startTime;

    @Schema(description = "可见性分析结束时间", example = "2024-01-02 00:00:00")
    /**
     * 可见性分析结束时间
     */
    private LocalDateTime endTime;
}
