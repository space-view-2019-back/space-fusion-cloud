package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2021-04-09
 **/

@AllArgsConstructor
public enum DataTransmissionConfigTypeEnum {

    FRAME_LENGTH(0, "遥测帧长度"),
    FIXED_VALUE(1, "固定值"),
    CHANNEL(2, "虚拟信道标识符"),
    CHANNEL_COUNT(3, "虚拟信道帧计数"),
    ADDRESS(4, "回放地址"),
    CHANNEL_DATA(5, "虚拟信道数据"),
    ERROR_CONTROL_CODE(6, "差错控制域"),
    RETRANSMIT_FLAG(7, "回放标志");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static DataTransmissionConfigTypeEnum getEnumByType(Integer type) {
        DataTransmissionConfigTypeEnum[] enums = DataTransmissionConfigTypeEnum.values();
        for (DataTransmissionConfigTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }

}
