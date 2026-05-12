package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * FUREQ13 单个点火弧段结果
 * 对应：表19-序号12,15,16,17
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FUREQ13_IgnitionTimingDTO {

    /**
     * 批次内点火序号 i (1-based)
     * i = 1, 2, ..., N_p'
     * 对应：表19-序号12
     */
    private int ignitionIndex;

    /**
     * 批次编号
     */
    private String batchNo;

    /**
     * 电推启动时刻 t_Msi (BJT)
     * 对应：表19-序号15
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime thrusterStartTime;

    /**
     * 电推点火开始时刻 t_p0i (BJT)
     * 对应：表19-序号16
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime ignitionStartTime;

    /**
     * 电推点火结束时刻 t_pfi (BJT)
     * 对应：表19-序号17
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime ignitionEndTime;

    /**
     * 电推点火时长
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    private Long ignitionSec;

    /**
     * 燃料消耗
     */
    private double estimatedFuel;

}