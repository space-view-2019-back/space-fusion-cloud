package com.ht.cloud.tcp.client;


import com.ht.cloud.enums.InformationTypeEnum;
import com.ht.cloud.model.vo.TcpConfigDetail;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class NettyMessage {

    private String tcpInfo;                 // 链路信息
    private TcpConfigDetail configDetail;   // 配置信息
    private String satelliteHex;           // 卫星名称
    private InformationTypeEnum typeEnum;   // 信息类别
    private String infoType;                // 信息类别
    private String sendSrc;                 // 发送方标识
    private String sendTar;                 // 接收方标识
    private String packageSeq;              // 包序号配置
    private String date;                    // 日期配置
    private String time;                    // 时间配置
    private Integer dataLength;             // 数据域长度
    private String telemetryData;           // 遥测数据
    private StringBuffer logBuffer = new StringBuffer();

    public NettyMessage(InformationTypeEnum typeEnum, String sendSrc, String telemetryData) {
        super();
        this.typeEnum = typeEnum;
        this.sendSrc = sendSrc;
        this.telemetryData = telemetryData;
    }

    @Override
    public String toString() {
        return "NettyMessage [tcpInfo=" + tcpInfo + ", satelliteHex=" + satelliteHex + ", typeEnum=" + typeEnum.getDesc()
                + "]";
    }

}
