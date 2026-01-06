package com.ht.cloud.model.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "寰宇资源申请通知DTO")
@Data
public class HyPlanAppNotifyDTO {

    @Schema(description = "供应商名称")
    private String provider;

    @Schema(description = "资源申请ID", required = true)
    @NotNull(message = "资源申请ID")
    private Long applicationId;

    /**
     * 描述
     */
    @Schema(description = "描述信息")
    private String description;

    /**
     * true-资源申请成功
     * false-资源申请失败
     */
    @Schema(description = "资源申请状态：true-成功 false-失败", required = true)
    @NotNull(message = "资源申请状态")
    private Boolean status;

}
