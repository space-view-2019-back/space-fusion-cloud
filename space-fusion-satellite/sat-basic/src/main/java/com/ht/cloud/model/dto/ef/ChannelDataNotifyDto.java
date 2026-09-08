package com.ht.cloud.model.dto.ef;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@Schema(description = "数传虚拟信道数据通知请求参数")
public class ChannelDataNotifyDto {

    /**
     * 卫星代号
     */
    @NotBlank
    @Schema(description = "卫星代号", requiredMode = Schema.RequiredMode.REQUIRED)
    private String satelliteIdentify;
    /**
     * 文件路径
     */
    @NotBlank
    @Schema(description = "数传文件ZIP包路径", requiredMode = Schema.RequiredMode.REQUIRED)
    private String filePath;

}