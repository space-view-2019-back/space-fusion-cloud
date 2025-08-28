package com.ht.cloud.model.dto.tcp;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OperateTcpStatusDTO {

    /**
     * Tcp的ID
     */
    @NotNull
    private Long tcpId;

    /**
     * 是否启用
     */
    @NotNull
    private boolean enable;

}
