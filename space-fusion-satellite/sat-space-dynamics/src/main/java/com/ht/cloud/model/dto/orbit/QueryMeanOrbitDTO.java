package com.ht.cloud.model.dto.orbit;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Schema(description = "查询平根轨道列表请求参数")
@Data

public class QueryMeanOrbitDTO {

    @Schema(description = "卫星ID集合", required = true)
    /**
     * 卫星ID集合
     */
    @NotEmpty
    private List<Long> satelliteIds ;

    @Schema(description = "开始时间", example = "2024-01-01 00:00:00")
    /**
     * 开始时间
     */
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime startTime;

    @Schema(description = "结束时间", example = "2024-01-02 00:00:00")
    /**
     * 结束时间
     */
    @JsonFormat(pattern = DatePattern.NORM_DATETIME_PATTERN)
    private LocalDateTime endTime;

}
