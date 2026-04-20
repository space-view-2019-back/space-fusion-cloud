package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Description: TCP 的使用类型
 *
 * @author wh
 * @date 2021年05月24日
 */
@Getter
@AllArgsConstructor
public enum ProviderTcpTypeEnum {

    RECEIVE_TELEMETRY(1, "遥测接收"),
    SEND_INSTRUCTION(2, "指令发送"),
    RECEIVE_DATA_TRANS(3, "实时数传"),
    WEBSOCKET(4, "WebSocket"),
    TEST_DATA(9, "测试服务端"),
    VEHICLE_SENSOR(10, "车辆传感器"),
    VEHICLE_GPS(11, "车辆GPS"),
    ;

    @JsonValue
    @EnumValue
    private Integer type;
    private String desc;

    @JsonCreator
    public static ProviderTcpTypeEnum getEnum(Integer type) {
        ProviderTcpTypeEnum[] enums = ProviderTcpTypeEnum.values();
        for (ProviderTcpTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public boolean isReceiveData() {
        return RECEIVE_TELEMETRY.equals(this) || RECEIVE_DATA_TRANS.equals(this);
    }

}
