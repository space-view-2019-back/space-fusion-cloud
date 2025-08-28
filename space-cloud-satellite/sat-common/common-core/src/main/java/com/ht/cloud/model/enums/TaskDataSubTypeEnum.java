package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
public enum TaskDataSubTypeEnum {


    /**
     * 遥测帧DAT文件类型
     */
    TELEMETRY_BACK_INTERVAL(1, 101, "帧回放间隔"),
    TELEMETRY_CORRECT_TIMEL(1, 102, "是否星时校准"),
    TELEMETRY_HEALTH_CHECK(1, 103, "是否异常判读"),
    TELEMETRY_PUSH_WEBSOCKET(1, 104, "是否推送WebSocket"),
    TELEMETRY_INSERT_TIME(1, 105, "插入时间"),

    /**
     * 遥测数据
     */
    CAN_BACK(5, 501, "是否回放"),
    CAN_UPLOAD_OBS(5, 502, "是否上传OBS"),

    /**
     * 数传数据
     */
    DATA_TRANSMISSION_NOTIFY(2, 201, "推送通知"),

    /**
     * 图像数据
     */
    IMAGING_CHANNEL(3, 301, "虚拟信道"),

    /**
     * AIS数据
     */
    AIS_OVERRIDE(4, 401, "是否覆盖"),
    ;

    private Integer type;

    private Integer subType;

    private String desc;

    public static List<TaskDataSubTypeEnum> getEnums(Integer type) {
        List<TaskDataSubTypeEnum> retList = new ArrayList<>();
        TaskDataSubTypeEnum[] enums = TaskDataSubTypeEnum.values();
        for (TaskDataSubTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                retList.add(temp);
            }
        }
        return retList;
    }

    public static TaskDataSubTypeEnum getEnum(Integer subType) {
        TaskDataSubTypeEnum[] enums = TaskDataSubTypeEnum.values();
        for (TaskDataSubTypeEnum temp : enums) {
            if (temp.getSubType().equals(subType)) {
                return temp;
            }
        }
        return null;
    }


}
