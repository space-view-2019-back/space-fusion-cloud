package com.ht.cloud.model.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.model.enums.TcpDataTypeEnum;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * <p>
 *
 * </p>
 *
 * @author JiachengLai
 * @since 2021-07-21
 */
@Data
@NoArgsConstructor
@EqualsAndHashCode(callSuper = false)
public class BProviderTcp {
    /**
     * 主键-int8雪花算法
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 运营商id，对应b_provider表id
     */
    private Long providerId;

    /**
     * tcp名称
     */
    private String name;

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
     * 是否为测试tcp，true-测试 false-正式
     */
    private boolean test;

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

    /*==========虚拟字段===========*/

    @TableField(exist = false)
    private List<RTcpConfig> tcpConfigs;

    @TableField(exist = false)
    private BProvider provider;

    /**
     * TCP 最后一个卫星配置，主要是为了打印直连的配置信息
     */
    @TableField(exist = false)
    private BSatellite lastSatellite;

    /**
     * 来源信息映射卫星，做来源过滤
     */
    @TableField(exist = false)
    protected Map<String, BSatellite> satelliteMap = new HashMap<>();

    @TableField(exist = false)
    @JsonProperty("isConnect")
    private boolean connect;

    @TableField(exist = false)
    @JsonProperty("isReceive")
    private boolean receive;

    public BProviderTcp(Long id, Long providerId, String host, Integer port, ProviderTcpTypeEnum type, boolean server, TcpDataTypeEnum dataType, String dataHandle) {
        this.id = id;
        this.providerId = providerId;
        this.host = host;
        this.port = port;
        this.type = type;
        this.server = server;
        this.dataType = dataType;
        this.dataHandle = dataHandle;
        this.enable = true;
    }

    public boolean nettyClient() {
        return !server;
    }

    public boolean nettyServer() {
        return !ProviderTcpTypeEnum.WEBSOCKET.equals(type) && !asciiServer()  && server;
    }

    public boolean asciiServer() {
        return ProviderTcpTypeEnum.VEHICLE_SENSOR.equals(type) && server;
    }

    public boolean nettySocket() {
        return ProviderTcpTypeEnum.WEBSOCKET.equals(type) && server;
    }

    public String getTcpDesc() {
        return String.format("%s:%s 【%s】", host, port, type.getDesc());
    }
}
