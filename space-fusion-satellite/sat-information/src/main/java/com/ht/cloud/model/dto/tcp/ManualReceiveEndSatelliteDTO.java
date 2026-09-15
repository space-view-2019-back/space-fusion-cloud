package com.ht.cloud.model.dto.tcp;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "手动触发圈次接收结束DTO")
public class ManualReceiveEndSatelliteDTO {

    /**
     * 卫星ID
     */
    @NotNull
    @Schema(description = "卫星ID")
    private Long satelliteId;

}
