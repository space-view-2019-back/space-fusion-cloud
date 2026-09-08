package com.ht.cloud.model.dto.telemetry;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.entity.BTelemetryPlan;
import com.ht.cloud.model.vo.TaskPlanDetailVO;
import io.swagger.v3.oas.annotations.media.Schema;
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
@Schema(description = "更新遥测值班日志请求参数")
public class UpdateTelemetryDutyLogDto extends QuerySatelliteDTO {

    @NotNull
    @Schema(description = "值班日志ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 值班日志
     */
    @Schema(description = "值班日志内容")
    private String dutyLog;

    /**
     * 异常日志
     */
    @Schema(description = "异常日志内容")
    private String errorLog;

}
