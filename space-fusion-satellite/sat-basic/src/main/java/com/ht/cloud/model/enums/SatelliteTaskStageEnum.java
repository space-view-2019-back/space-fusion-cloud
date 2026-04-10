package com.ht.cloud.model.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SatelliteTaskStageEnum {

    FLIGHT_CONTROL_TEST(1, "飞控测试段"),
    ON_ORBIT_DEPLOYMENT(2, "在轨部署段"),
    MISSION(3, "任务段"),
    DEORBIT_PHASE(4, "离轨段"),
    DEORBITED(5, "已离轨");

    @JsonValue
    @EnumValue
    private final Integer type;
    private final String desc;

    @JsonCreator
    public static SatelliteTaskStageEnum getEnum(Integer type) {
        SatelliteTaskStageEnum[] enums = SatelliteTaskStageEnum.values();
        for (SatelliteTaskStageEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
