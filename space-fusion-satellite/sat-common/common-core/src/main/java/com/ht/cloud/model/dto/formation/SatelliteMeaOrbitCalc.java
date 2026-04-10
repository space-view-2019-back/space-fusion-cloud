package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.DatePattern;
import cn.hutool.core.date.LocalDateTimeUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;


@Data
@NoArgsConstructor
public class SatelliteMeaOrbitCalc {

    /**
     * 圈次ID
     */
    @NotNull
    private Long telemetryPlanId;

    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 轨控计划ID
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN)
    private LocalDateTime satelliteTime;

    /**
     * GNSS 数据列表
     */
    private List<SatelliteGnssData> gnssDataList;

    public SatelliteMeaOrbitCalc(Long satelliteId, LocalDateTime satelliteTime) {
        this.satelliteId = satelliteId;
        this.satelliteTime = satelliteTime;
    }
}
