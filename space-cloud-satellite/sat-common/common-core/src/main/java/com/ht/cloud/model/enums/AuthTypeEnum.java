package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AuthTypeEnum {

    /**
     * 参数订阅
     */
    PARAM_SUBSCRIBE(0),

    /**
     * 参数查询
     */
    PARAM_QUERY(1),
    /**
     * 多星参数查询
     */
    DOUBLE_PARAM_QUERY(2),
    ;

    @EnumValue
    @JsonValue
    private Integer type;


    @JsonCreator
    public static AuthTypeEnum getEnum(Integer type) {
        AuthTypeEnum[] enums = AuthTypeEnum.values();
        for (AuthTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
