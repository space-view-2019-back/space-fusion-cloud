package com.ht.cloud.vo.tcp;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Schema(description = "TCP配置视图对象")
@Data
public class TcpConfigVo {

    /**
     * id
     */
    @Schema(description = "配置ID")
    private Long id;

    /**
     * b_provider_tcp的ID
     */
    @Schema(description = "TCP服务ID")
    private Long tcpId;


    /**
     * b_satellite的ID
     */
    @Schema(description = "卫星ID")
    private Long satelliteId;

    /**
     * 卫星名称
     */
    @Schema(description = "卫星名称")
    private String satelliteName;

    /**
     * 卫星标识(16进制)
     */
    @Schema(description = "卫星标识(16进制)")
    private String satelliteCode;

    /**
     * 接收状态（TCP类型为 遥测接收，才会需要）
     */
    @Schema(description = "接收状态：true-已接收 false-未接收")
    private boolean receive;

}
