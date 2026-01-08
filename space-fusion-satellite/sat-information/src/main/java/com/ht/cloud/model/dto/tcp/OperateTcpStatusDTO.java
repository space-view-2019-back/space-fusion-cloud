package com.ht.cloud.model.dto.tcp;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Schema(description = "TCP状态操作DTO")
@Data
public class OperateTcpStatusDTO {

    /**
     * Tcp的ID
     */
    @Schema(description = "TCP服务ID", required = true)
    @NotNull
    private Long tcpId;

    /**
     * 是否启用
     */
    @Schema(description = "是否启用：true-启用 false-禁用", required = true)
    @NotNull
    private boolean enable;

}
