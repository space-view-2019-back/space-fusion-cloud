package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.sf.core.utils.StrUtil;
import lombok.AllArgsConstructor;
import lombok.Setter;

/**
 * @program: sat-manager-cloud
 * @description:
 * @author: JiachengLai
 * @create: 2022-11-13
 **/

@AllArgsConstructor
public enum DataTransmissionFieldTypeEnum {
    FIXED_VALUE("固定值"),
    CHANNEL("虚拟信道标识符"),
    CHANNEL_COUNT("虚拟信道帧计数"),
    RETRANSMIT_FLAG("回放标识"),
    RETRANSMIT_ADDRESS("回放地址"),
    CHANNEL_DATA("有效数据域"),
    ERROR_CONTROL_CODE("差错控制域");

    @Setter
    @EnumValue
    private String desc;

    @JsonCreator
    public static DataTransmissionFieldTypeEnum getEnumByDesc(String desc) {
        if (StrUtil.isEmpty(desc)) {
            return null;
        }

        DataTransmissionFieldTypeEnum[] enums = DataTransmissionFieldTypeEnum.values();
        for (DataTransmissionFieldTypeEnum temp : enums) {
            if (temp.desc.equals(desc)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public String getDesc() {
        return desc;
    }

}
