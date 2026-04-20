package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.ht.cloud.model.bo.formation.OrbitControlPlanConfig;
import com.ht.cloud.model.bo.formation.OrbitSatellitePlanConfig;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SatelliteFormationParamTypeEnum {

    RELATIVE_ARG_OF_LAT(0, "相对纬度幅角",null),
    RELATIVE_RAAN(1, "相对升交点赤经",null),
    FORMATION_BASIC_PARAM(2, "构型基础参数", OrbitControlPlanConfig.class),
    FORMATION_SATELLITE_CFG(3, "备选基准星构建", null),
    ;

    @JsonValue
    @EnumValue
    private final Integer code;
    private final String desc;
    private final Class<?> jsonCls;

    @JsonCreator
    public static SatelliteFormationParamTypeEnum getEnum(Integer code) {
        for (SatelliteFormationParamTypeEnum item : values()) {
            if (item.code.equals(code)) {
                return item;
            }
        }
        throw new IllegalArgumentException("未知的 RelativeParamTypeEnum code: " + code);
    }
}
