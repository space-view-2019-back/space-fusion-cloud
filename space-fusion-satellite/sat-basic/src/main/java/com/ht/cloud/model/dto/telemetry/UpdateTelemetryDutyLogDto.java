package com.ht.cloud.model.dto.telemetry;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.vo.TaskPlanDetailVO;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class UpdateTelemetryDutyLogDto extends QuerySatelliteDTO {

    @NotNull
    private Long id;

    /**
     * 值班日志
     */
    private String dutyLog;

    /**
     * 异常日志
     */
    private String errorLog;

}
