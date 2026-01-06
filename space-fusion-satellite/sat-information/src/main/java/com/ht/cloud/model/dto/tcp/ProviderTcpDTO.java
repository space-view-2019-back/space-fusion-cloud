package com.ht.cloud.model.dto.tcp;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.ObjectUtil;
import com.ht.cloud.model.entity.BProviderTcp;
import com.ht.cloud.model.entity.RTcpConfig;
import com.ht.cloud.model.enums.ProviderTcpTypeEnum;
import com.ht.cloud.model.enums.TcpDataTypeEnum;
import com.ht.cloud.utils.ServiceUtil;
import com.ht.cloud.vo.tcp.TcpConfigVo;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Schema(description = "TCP服务配置DTO")
@Data
public class ProviderTcpDTO {

    /**
     * 主键-int8雪花算法
     */
    @Schema(description = "主键ID，新增时为空")
    private Long id;

    /**
     * 运营商id，对应b_provider表id
     */
    @Schema(description = "供应商ID", required = true)
    @NotNull
    private Long providerId;


    /**
     * tcp域名
     */
    @Schema(description = "TCP域名或IP地址", required = true, example = "192.168.1.100")
    @NotBlank
    private String host;

    /**
     * tcp端口
     */
    @Schema(description = "TCP端口号", required = true, example = "8080")
    @NotNull
    private Integer port;

    /**
     * 使用类型，1-遥测帧接收  2-指令发送 3-实时数传接收
     */
    @Schema(description = "TCP使用类型：1-遥测帧接收 2-指令发送 3-实时数传接收", required = true)
    @NotNull
    private ProviderTcpTypeEnum type;

    /**
     * tcp类型，true-服务端 false-客户端
     */
    @Schema(description = "TCP类型：true-服务端 false-客户端")
    private boolean server;

    /**
     * 数据协议类型
     * 1. 直连
     * 2. 直连 (加密） //这种暂时不支持
     * 3. 运营商协议
     * 4. 运营商协议（加密）
     */
    @Schema(description = "数据协议类型：1-直连 2-直连(加密) 3-运营商协议 4-运营商协议(加密)", required = true)
    @NotNull
    private TcpDataTypeEnum dataType;

    /**
     * 数据协议类型处理
     */
    @Schema(description = "数据协议处理配置")
    private String dataHandle;

    /**
     * 配置列表
     */
    @Schema(description = "TCP配置列表，包含卫星ID和卫星代码", required = true)
    @NotEmpty
    private List<TcpConfigDTO> tcpConfigs;

    public BProviderTcp tranEty() {
        Long gid = ObjectUtil.isNull(id) ? IdUtil.getSnowflakeNextId() : id;
        BProviderTcp providerTcp = new BProviderTcp(gid, providerId, host, port, type, server, dataType, dataHandle);
        providerTcp.setName(ServiceUtil.instance.getProviderMap().get(providerId).getName() + "@" + type.getDesc());
        return providerTcp;
    }

    public List<RTcpConfig> tranCfgEty(Long tcpId) {
        return tcpConfigs.stream().filter(item-> ServiceUtil.instance.getSatelliteMap().containsKey(item.getSatelliteId())).map(item -> new RTcpConfig(IdUtil.getSnowflakeNextId(), tcpId, item.getSatelliteId(), item.getSatelliteCode())).toList();
    }

}
