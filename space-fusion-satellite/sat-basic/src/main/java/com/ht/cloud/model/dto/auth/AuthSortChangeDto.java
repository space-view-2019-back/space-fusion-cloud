package com.ht.cloud.model.dto.auth;

import com.ht.cloud.model.dto.QuerySatelliteDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.List;

@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
@Schema(description = "授权参数顺序调整请求参数")
public class AuthSortChangeDto extends QuerySatelliteDTO {

    /**
     * id
     */
    @NotNull
    @Schema(description = "授权范围ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;

    /**
     * 移动后ID的顺序
     */
    @NotEmpty
    @Schema(description = "调整后的关联参数ID顺序", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> refIds;

}
