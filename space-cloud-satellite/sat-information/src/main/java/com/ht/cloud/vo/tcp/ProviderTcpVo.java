package com.ht.cloud.vo.tcp;

import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.model.enums.TcpDataTypeEnum;
import lombok.Data;

import java.util.List;


@Data
public class ProviderTcpVo {

    /**
     * 主键-int8雪花算法
     */
    private Long id;

    /**
     * 运营商id，对应b_provider表id
     */
    private Long providerId;

    /**
     * 供应商名称
     */
    private String providerName;

    /**
     * tcp域名
     */
    private String host;

    /**
     * tcp端口
     */
    private Integer port;

    /**
     * 是否启用，false-禁用 true-启用
     */
    private boolean enable;


    /**
     * 使用类型，1-遥测帧接收  2-指令发送 3-实时数传接收
     */
    private ProviderTcpTypeEnum type;

    /**
     * tcp类型，true-服务端 false-客户端
     */
    private boolean server;

    /**
     * 数据协议类型
     * 1. 直连
     * 2. 直连 (加密） //这种暂时不支持
     * 3. 运营商协议
     * 4. 运营商协议（加密）
     */
    private TcpDataTypeEnum dataType;

    /**
     * 数据协议类型处理
     */
    private String dataHandle;


    /**
     * 连接状态
     */
    private boolean connect;


    /**
     * 配置列表
     */
    private List<TcpConfigVo> tcpConfigs;

}
