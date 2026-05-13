package com.ht.cloud.model.enums.algorithmCalc;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum QueryAuthParamSourceEnum {

    /**
     * 默认
     */
    DEFAULT(0, "默认"),

    /**
     * 历史遥测查询
     */
    HISTORY_TELEMETRY(1, "历史遥测查询"),
    ;

    @EnumValue
    @JsonValue
    private Integer type;

    private String desc;

    @JsonCreator
    public static QueryAuthParamSourceEnum getEnum(Integer type) {
        QueryAuthParamSourceEnum[] enums = QueryAuthParamSourceEnum.values();
        for (QueryAuthParamSourceEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
