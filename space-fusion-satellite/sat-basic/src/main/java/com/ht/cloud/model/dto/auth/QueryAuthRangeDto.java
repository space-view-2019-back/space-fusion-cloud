package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import com.ht.cloud.model.enums.AuthTypeEnum;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "授权范围查询请求参数")
public class QueryAuthRangeDto extends QuerySatelliteDTO {

    /**
     * 授权类型
     */
    @NotNull
    @Schema(description = "授权类型", requiredMode = Schema.RequiredMode.REQUIRED)
    private AuthTypeEnum authType;

}
