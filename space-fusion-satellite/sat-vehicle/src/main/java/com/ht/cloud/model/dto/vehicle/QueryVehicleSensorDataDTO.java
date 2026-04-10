package com.ht.cloud.model.dto.vehicle;

import cn.hutool.core.date.DatePattern;
import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
public class QueryVehicleSensorDataDTO {

    /**
     * 车次ID
     */
    @NotNull
    private Long vehicleTrainId;

    /**
     * 开始时间
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime startTime;

    /**
     * 结束时间
     */
    @NotNull
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = DatePattern.NORM_DATETIME_PATTERN, timezone = "GMT+8")
    private LocalDateTime endTime;

    /**
     * 查询Key
     */
    private List<String> paramKeys;

}
