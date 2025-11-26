package com.ht.cloud.model.bo;

import com.ht.cloud.model.vo.TelemetryParseConfig;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @program: sat-manager-cloud
 * @description: 遥测数据信息
 * @author: JiachengLai
 * @create: 2021-03-31
 **/

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TelemetryFrameDataMessage {
    /**
     * 卫星ID
     */
    private Long satelliteId;

    /**
     * 遥测帧内容
     */
    private byte[] data;

    /**
     * 是否为北斗短报文
     */
    private boolean bds;

    /**
     * 遥测帧解析配置
     */
    private TelemetryParseConfig parseConfig;

    public TelemetryFrameDataMessage(Long satelliteId, TelemetryParseConfig parseConfig) {
        this.satelliteId = satelliteId;
        this.parseConfig = parseConfig;
    }

    public TelemetryFrameDataMessage(Long satelliteId, byte[] data) {
        this.satelliteId = satelliteId;
        this.data = data;
        this.parseConfig = new TelemetryParseConfig(TelemetryParseConfig.DataTypeEnum.ONLY_UNPACK_PACKAGE);
    }

    public TelemetryFrameDataMessage(boolean decryptData, Long satelliteId, byte[] data) {
        this.satelliteId = satelliteId;
        this.data = data;
        this.parseConfig = new TelemetryParseConfig(TelemetryParseConfig.DataTypeEnum.ONLY_UNPACK_PACKAGE);
        this.parseConfig.setDecryptData(decryptData);
    }

    public TelemetryFrameDataMessage(Long satelliteId, byte[] data, TelemetryParseConfig parseConfig) {
        this.satelliteId = satelliteId;
        this.data = data;
        this.parseConfig = parseConfig;
    }
}
