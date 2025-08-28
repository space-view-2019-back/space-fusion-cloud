package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * @author wh
 * @date 2021年05月24日
 */
@Getter
@AllArgsConstructor
public enum TcpDataTypeEnum {

    SOURCE(1, "直连"),
    SOURCE_SECRECY(2, "直连-加密"),
    STATION(3, "运营商协议"),
    STATION_SECRECY(4, "运营商协议-加密"),
    QXSJ(5, "千星自定义 1ACFFC1D_数据长度_数据包装"),
    ;

    @EnumValue
    @JsonValue
    private Integer type; // handleType
    private String desc; // 描述值

    @JsonCreator
    public static TcpDataTypeEnum getEnum(Integer type) {
        TcpDataTypeEnum[] enums = TcpDataTypeEnum.values();
        for (TcpDataTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
