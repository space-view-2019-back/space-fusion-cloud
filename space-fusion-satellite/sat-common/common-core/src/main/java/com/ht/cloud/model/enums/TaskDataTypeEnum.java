package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
public enum TaskDataTypeEnum {

    TELEMETRY_FRAME_FILE(1, "遥测帧数据"),
    DATA_TRANSMISSION_TASK_FILE(2, "数传数据"),
    IMAGING_TASK_FILE(3, "成像数据"),
    AIS_FILE(4, "AIS数据"),
    CAN_FILE(5, "CAN数据"),
    DATA_FILE_485(8, "485数据"),
    DCS_FILE(6, "DCS数据"),
    CAN_TELEMETRY_FRAME_FILE(7, "CAN遥测帧数据"),
    TELEMETRY_AOS_FRAME_FILE(11, "遥测帧数据_随路"),
    OTHER_DATA(99, "其他数据"),
    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static TaskDataTypeEnum getEnumByType(Integer type) {
        TaskDataTypeEnum[] enums = TaskDataTypeEnum.values();
        for (TaskDataTypeEnum temp : enums) {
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
