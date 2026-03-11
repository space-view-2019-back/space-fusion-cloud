package com.ht.cloud.model.dto.orekitCalc;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 卫星地影周期查询DTO
 */
@Data
public class EclipseCycleQueryDTO {

    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    /**
     * 查询开始时间
     */
    @NotNull
    private LocalDateTime startTime;

    /**
     * 查询结束时间
     */
    @NotNull
    private LocalDateTime endTime;

    /**
     * 从最新数据往前取的圈次数量，为 null 时返回查询时间段内所有完整圈次
     */
    private Integer periodCount;
}
