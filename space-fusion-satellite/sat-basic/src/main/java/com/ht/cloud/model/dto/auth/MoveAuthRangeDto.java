package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "移除授权请求参数")
public class MoveAuthRangeDto extends QuerySatelliteDTO {

    /**
     * id
     */
    @NotNull
    @Schema(description = "授权范围ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

}
