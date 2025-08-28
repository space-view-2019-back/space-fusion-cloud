package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AisPushChannelEnum {

    PUSH_CXY(1, "推送-船讯网", "cxw-ais/%s/%s"),
    PUSH_OHX(2, "推送-瓯海星", ""),
    PUSH_DFH(3, "推送-东方红", "dfh-ais/%s/%s"),
    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    private String path;

    @JsonCreator
    public static AisPushChannelEnum getEnum(Integer type) {
        AisPushChannelEnum[] enums = AisPushChannelEnum.values();
        for (AisPushChannelEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public String getObsPath(String sateEnName, String fileName) {
        return String.format(getPath(), sateEnName, fileName);
    }
}
