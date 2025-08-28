package com.ht.cloud.model.vo;

import com.ht.cloud.model.bo.DataTransmissionMessageBO;
import com.ht.cloud.model.entity.BSatellite;
import com.ht.cloud.model.enums.InformationTypeEnum;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
public class NettyMessage {

    private String tcpInfo;                 // 链路信息
    private BSatellite satellite;           // 卫星名称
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
    private List<DataTransmissionMessageBO> transDatas = new ArrayList<>();        // 数传数据
    private boolean isSuccessAck = false;
    private StringBuffer logBuffer = new StringBuffer();

    @Override
    public String toString() {
        return "NettyMessage [tcpInfo=" + tcpInfo + ", satelliteName=" + satellite.getCnName() + ", typeEnum=" + typeEnum.getDesc()
                + "]";
    }

    public NettyMessage(InformationTypeEnum typeEnum, String sendSrc, String telemetryData, BSatellite satellite) {
        super();
        this.typeEnum = typeEnum;
        this.sendSrc = sendSrc;
        this.telemetryData = telemetryData;
        this.satellite = satellite;
        this.isSuccessAck = true;
    }

}
