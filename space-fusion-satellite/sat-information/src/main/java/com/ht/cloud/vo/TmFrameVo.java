package com.ht.cloud.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "遥测帧视图对象")
@Data
@NoArgsConstructor
public class TmFrameVo {

    @Schema(description = "卫星ID", required = true)
    @NotNull
    private Long satelliteId;

    @Schema(description = "供应商ID", required = true)
    @NotNull
    private Long providerId;

    @Schema(description = "源标识")
    private String srcMark;

    @Schema(description = "遥测帧数据", required = true)
    @NotBlank
    private String frame;

}
