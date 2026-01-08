package com.ht.cloud.model.dto.orbit;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "查询相对相位图请求参数")
@Data

public class QueryMeanOrbitElementDTO{

    @Schema(description = "卫星ID集合", required = true)
    /**
     * 卫星ID集合
     */
    @NotEmpty
    private List<Long> satelliteIds ;

    @Schema(description = "查询时间点", required = true, example = "2024-01-01 12:00:00")
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    @NotNull
    private LocalDateTime dateTime;

}
