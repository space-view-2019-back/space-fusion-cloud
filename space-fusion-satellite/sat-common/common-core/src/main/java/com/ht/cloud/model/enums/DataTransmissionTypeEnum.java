package com.ht.cloud.model.enums;

import com.sf.core.exception.InvalidParamException;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum DataTransmissionTypeEnum {
    SEQUENTIAL_PLAYBACK(1, "顺序回放"),
    VIDEO_PLAYBACK(2, "视频回放"),
    ADDRESS_PLAYBACK(3, "按地址回放");

    private Integer type;
    private String description;

    public static DataTransmissionTypeEnum getEnumByType(Integer type) {
        DataTransmissionTypeEnum[] enums = DataTransmissionTypeEnum.values();
        for (DataTransmissionTypeEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
       throw new InvalidParamException("不存在该枚举项");
    }

    public static DataTransmissionTypeEnum getEnumByDescription(String description) {
        DataTransmissionTypeEnum[] enums = DataTransmissionTypeEnum.values();
        for (DataTransmissionTypeEnum temp : enums) {
            if (temp.description.equals(description)) {
                return temp;
            }
        }
       throw new InvalidParamException("不存在该枚举项");
    }
}
