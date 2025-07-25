package com.ht.cloud.model.dto.tcp;

import com.ht.cloud.model.dto.QueryAnySatelliteDTO;
import lombok.Data;

@Data
public class QueryTcpListDTO extends QueryAnySatelliteDTO {

    /**
     * 是否启用
     */
    private Boolean enable;

    /**
     * 供应商ID
     */
    private Long providerId;

    /**
     * 端口信息
     */
    private String hostInfo;

    private boolean test;

}
