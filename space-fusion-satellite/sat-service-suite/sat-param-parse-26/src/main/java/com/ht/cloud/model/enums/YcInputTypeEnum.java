package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum YcInputTypeEnum {

    /**
     * COMMENT ON COLUMN "public"."b_param"."para_value_type" IS '工程值类型(1-无符号整型 2-有符号整型 3-浮点 4-双精度)';
     */

    Fun00011("format01", "1", "无符号整数", "无符号整型数据的直读处理"),
    Fun00012("format03", "3", "单精度浮点数", "单精度浮点型数据的直读处理"),
    Fun00013("format04", "4", "双精度浮点数", "双精度浮点型数据的直读处理"),
    Fun00014("format02", "2", "补码整数", "补码整型数据的直读处理"),
    ;

    @JsonValue
    @EnumValue
    private final String type26;
    private final String aitType;
    private final String desc;
    private final String descHandle;

    @JsonCreator
    public static YcInputTypeEnum getEnum(Integer paraValueType) {
        String checkAitType = String.valueOf(paraValueType);
        for (YcInputTypeEnum ety : YcInputTypeEnum.values()) {
            if (ety.getAitType().equals(checkAitType)) {
                return ety;
            }
        }
        return null;
    }
}
