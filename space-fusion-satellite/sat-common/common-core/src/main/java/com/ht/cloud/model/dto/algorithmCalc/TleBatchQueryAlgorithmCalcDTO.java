package com.ht.cloud.model.dto.algorithmCalc;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TleBatchQueryAlgorithmCalcDTO {
    /**
     * 卫星id
     */
    @NotNull
    private Long satelliteId;

    /**
     * 开始时间
     */
    @NotNull
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @NotNull
    private LocalDateTime endTime;
}
