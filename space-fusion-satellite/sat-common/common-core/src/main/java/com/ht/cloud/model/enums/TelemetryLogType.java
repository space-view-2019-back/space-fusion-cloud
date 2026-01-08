package com.ht.cloud.model.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TelemetryLogType {

    /**
     * 队列日志
     */
    QUEUE(0),

    /**
     * 遥测帧质量日志
     */
    QUALITY(1),


    ;

    @JsonValue
    @EnumValue
    private Integer type;


    @JsonCreator
    public static TelemetryLogType Integer(Integer type) {
        TelemetryLogType[] enums = TelemetryLogType.values();
        for (TelemetryLogType temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
