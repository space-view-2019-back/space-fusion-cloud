package com.ht.cloud.model.dto.auth;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "复制授权信息请求参数")
public class AuthRangeCopyDto{

    /**
     * id
     */
    @NotNull
    @Schema(description = "待复制的授权范围ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long id;


    /**
     * 授权名称
     */
    @NotBlank
    @Schema(description = "复制后的授权名称", requiredMode = Schema.RequiredMode.REQUIRED)
    private String authName;
    /**
     * 卫星ID
     */

    @NotEmpty
    @Schema(description = "目标卫星ID集合", requiredMode = Schema.RequiredMode.REQUIRED)
    protected List<Long> tarSatelliteIds;

}
