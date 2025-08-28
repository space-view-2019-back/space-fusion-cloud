package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 遥测参数解析协议类型枚举类
 */
@Getter
@AllArgsConstructor
public enum ProcIdTypeEnum {
    UNKNOWN(0, "未知"),
    COMPLEMENT(67, "补码"), // 补码就是有符号整型
    DOUBLE(68, "双精度"),
    CURVE(69, "曲线"),
    FLOAT(70, "浮点"),
    DESCRIPTION(77, "描述"),
    UNSIGNED_INT(82, "无符号整型"), // 直读就是无符号整型
    TEMPERATURE(84, "温度"),
    ASCII(87, "外挂处理"),
    COMPLEMENT_CURVE(88, "补码曲线"),
    FUNCTION(90, "函数"),
    FORMULA(91, "公式"),
    SOURCE_CODE(92, "源码"),  // 这种不需要任何处理，适用于字节数较多的参数
    ;

    @EnumValue
    @JsonValue
    private final Integer type;

    private final String desc;

    @JsonCreator
    public static ProcIdTypeEnum getEnumByType(Integer type) {
        ProcIdTypeEnum[] enums = ProcIdTypeEnum.values();
        for (ProcIdTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
