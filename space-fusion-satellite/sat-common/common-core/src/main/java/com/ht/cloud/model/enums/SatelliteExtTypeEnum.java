package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 卫星扩展配置类型枚举。
 * <p>
 * 与 b_satellite_ext.type 字段配合使用，标识每条扩展记录的语义。
 * </p>
 *
 * @author Wh
 * @since 2026-07-17
 */
@Getter
@AllArgsConstructor
public enum SatelliteExtTypeEnum {

    /**
     * 太敏安装矩阵 C_SENSOR(3x3)，value_json 形如：
     * [[1,0,0],[0,-0.642787609686539,-0.766044443118978],[0,0.766044443118978,-0.642787609686539]]
     */
    SUN_SENSOR_MATRIX("SUN_SENSOR_MATRIX", "太敏安装矩阵"),
    ;

    @EnumValue
    @JsonValue
    private String code;

    private String desc;

    @JsonCreator
    public static SatelliteExtTypeEnum getEnumByCode(String code) {
        if (code == null) {
            return null;
        }
        for (SatelliteExtTypeEnum e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        return null;
    }
}
