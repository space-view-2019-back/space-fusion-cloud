package com.ht.cloud.model.dto.tcp;

import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "TCP服务列表查询DTO")
public class QueryTcpListDTO extends QueryAnySatelliteDTO {

    /**
     * 是否启用
     */
    @Schema(description = "是否启用")
    private Boolean enable;

    /**
     * 供应商ID
     */
    @Schema(description = "供应商ID")
    private Long providerId;

    /**
     * 端口信息
     */
    @Schema(description = "端口信息")
    private String hostInfo;

    @Schema(description = "是否为测试模式")
    private boolean test;

}
