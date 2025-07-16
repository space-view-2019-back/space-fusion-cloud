package com.wfms.dto;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.annotations.ApiModelProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class DateCycle {

    @ApiModelProperty(value = "起始时间", example = "2023-01-01 12:00:00")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN)
    @NotNull(message = "起始时间必填")
    private LocalDateTime startDate;

    @ApiModelProperty(value = "工作时间长", example = "1")
    @NotNull(message = "工作时间长必填")
    private Long addHour;
}
