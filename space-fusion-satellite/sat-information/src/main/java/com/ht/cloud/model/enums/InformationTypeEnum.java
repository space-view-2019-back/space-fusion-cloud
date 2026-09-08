package com.ht.cloud.model.enums;

import com.ht.cloud.model.vo.TelemetryParseConfig;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Description: 数据类型标识
 *
 * @author wh
 * @date 2021年05月24日
 */
@Getter
@AllArgsConstructor
public enum InformationTypeEnum {

    TELEMETRY("telemetry", "卫星遥测"),
    TELEMETRY_AOS("telemetry_aos", "卫星遥测(随路)"),
    TELEMETRY_PLAYBACK("telemetry_playback", "卫星遥测(回放)"),
    INSTRUCTION("instruction", "卫星遥控"),
    INSTRUCTION_AOS("instruction_aos", "卫星遥控(随路)"),
    HEARTBEAT("heartbeat", "链路监视"),
    ACK("ack", "应答"),
    SMALL_COMPARE("small_compare", "小环比对"),
    DATA_TRANS("data_trans", "数传数据"),
    ;

    private String code;
    private String desc;

    public static InformationTypeEnum getEnum(String code) {
        for (InformationTypeEnum enums : InformationTypeEnum.values()) {
            if (enums.getCode().equals(code)) {
                return enums;
            }
        }
        return null;
    }
    /**
     * 数据类型
     */
    public TelemetryParseConfig.DataTypeEnum getDataType() {
        return this.equals(TELEMETRY)?TelemetryParseConfig.DataTypeEnum.REALTIME:TelemetryParseConfig.DataTypeEnum.REALTIME_AOS;
    }

}
