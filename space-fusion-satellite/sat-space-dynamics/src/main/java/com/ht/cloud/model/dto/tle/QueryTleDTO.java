package com.ht.cloud.model.dto.tle;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;

@Schema(description = "查询TLE数据请求参数")
@Data

public class QueryTleDTO {

    @Schema(description = "卫星ID",  example = "1")
    /**
     * 卫星ID
     */
    @NotNull
    private Long satelliteId;

    @Schema(description = "开始时间",  example = "2024-01-01 00:00:00")
    /**
     * 开始时间
     */
    @NotNull
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    @Schema(description = "结束时间",  example = "2024-01-02 00:00:00")
    /**
     * 结束时间
     */
    @NotNull
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

}
