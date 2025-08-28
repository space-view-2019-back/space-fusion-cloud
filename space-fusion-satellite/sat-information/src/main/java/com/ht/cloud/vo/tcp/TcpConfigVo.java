package com.ht.cloud.vo.tcp;

import lombok.Data;


@Data
public class TcpConfigVo {

    /**
     * id
     */
    private Long id;

    /**
     * b_provider_tcp的ID
     */
    private Long tcpId;


    /**
     * b_satellite的ID
     */
    private Long satelliteId;

    /**
     * 卫星名称
     */
    private String satelliteName;

    /**
     * 卫星标识(16进制)
     */
    private String satelliteCode;

    /**
     * 接收状态（TCP类型为 遥测接收，才会需要）
     */
    private boolean receive;

}
