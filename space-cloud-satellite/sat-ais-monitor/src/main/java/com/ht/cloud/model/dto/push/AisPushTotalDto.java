package com.ht.cloud.model.dto.push;

import com.ht.cloud.model.enums.AisPushTotalEnum;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data

public class AisPushTotalDto {

    /**
     * 查询时间段-开始
     */
    @NotNull
    private LocalDate startDate;

    /**
     * 查询时间段-结束
     */
    @NotNull
    private LocalDate endDate;


    @NotNull
    private AisPushTotalEnum totalType;


    private List<Long> satelliteIds;

    private LocalDateTime startTime;


    private LocalDateTime endTime;

}
