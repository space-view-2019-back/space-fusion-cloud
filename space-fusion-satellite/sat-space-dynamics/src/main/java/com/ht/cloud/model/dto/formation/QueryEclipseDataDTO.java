package com.ht.cloud.model.dto.formation;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;


@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class QueryEclipseDataDTO extends QuerySatelliteDTO {
    /**
     * 小时数
     */
    @NotNull
    @Min(value = 24)
    @Max(value = 240)
    private Integer hour;

}
