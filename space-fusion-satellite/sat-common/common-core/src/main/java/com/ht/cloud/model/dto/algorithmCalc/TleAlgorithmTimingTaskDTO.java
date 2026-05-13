package com.ht.cloud.model.dto.algorithmCalc;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TleAlgorithmTimingTaskDTO {
    /**
     * 卫星id
     */
    @NotNull
    private Long satelliteId;

}
