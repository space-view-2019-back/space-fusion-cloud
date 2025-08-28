package com.ht.cloud.model.vo;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TcpConfig {

    /**
     * 端口
     */
    private int port;

    /**
     * tcp 配置详情
     */
    private List<TcpConfigDetail> detailList;

}
