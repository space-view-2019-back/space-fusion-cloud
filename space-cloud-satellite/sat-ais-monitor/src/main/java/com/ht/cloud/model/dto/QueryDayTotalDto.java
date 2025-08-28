package com.ht.cloud.model.dto;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * <p>
 *
 * </p>
 *
 * @author wh
 * @since 2024-08-08
 */
@Data
@NoArgsConstructor
public class QueryDayTotalDto {

    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATE_PATTERN, timezone = "GMT+8")
    private LocalDate date;

    @NotNull
    private Long satelliteId;

    private LocalDateTime sTime;
    private LocalDateTime eTime;

}
