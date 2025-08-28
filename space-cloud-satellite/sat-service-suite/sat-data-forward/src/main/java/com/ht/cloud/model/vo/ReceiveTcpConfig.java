package com.ht.cloud.model.vo;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReceiveTcpConfig {

    /**
     * tcp域名
     */
    private String host;

    /**
     * tcp端口
     */
    private Integer port;


    private boolean hexBit = false;

    /**
     * tcp 配置详情
     */
    private List<TcpConfigDetail> detailList;

    public String getClientInfo() {
        return host + ":" + port;
    }
}
