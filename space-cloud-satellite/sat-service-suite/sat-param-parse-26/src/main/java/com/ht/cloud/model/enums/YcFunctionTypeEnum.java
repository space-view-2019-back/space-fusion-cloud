package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum YcFunctionTypeEnum {

    /**
     * COMMENT ON COLUMN "public"."b_param"."raw_value_type" IS '源码值类型(65-浮点 66-双精度 68-无符号整型 73-有符号整型)';
     * <p>
     * COMMENT ON COLUMN "public"."b_param"."proc_id" IS '处理方法(67-补码 68-双精度 69-曲线 70-浮点 77-描述 82-直读 84-温度 87-外挂处理 88-补码曲线)';
     */

    Fun00011("Func0001", "68-82", "无符号整型数据的直读处理", "无符号整型"),
    Fun00012("Func0001", "65-77", "无符号整型数据的直读处理", "无符号整型"),
    Fun00013("Func0001", "66-77", "无符号整型数据的直读处理", "无符号整型"),
    Fun00014("Func0001", "68-77", "无符号整型数据的直读处理", "无符号整型"),
    Fun00015("Func0001", "63-77", "无符号整型数据的直读处理", "无符号整型"),

    Fun00021("Func0002", "73-67", "补码整型数据的直读处理", "补码整型"),
    Fun00022("Func0002", "66-67", "补码整型数据的直读处理", "补码整型"),

    Fun00031("Func0003", "65-82", "单精度浮点型数据的直读处理", "单精度浮点型"),
    Fun00032("Func0003", "65-70", "单精度浮点型数据的直读处理", "单精度浮点型"),
    Fun00033("Func0003", "66-70", "单精度浮点型数据的直读处理", "单精度浮点型"),
    Fun00034("Func0003", "73-70", "单精度浮点型数据的直读处理", "单精度浮点型"),

    Fun00041("Func0004", "66-82", "双精度浮点型数据的直读处理", "双精度浮点型"),
    Fun00042("Func0004", "66-70", "双精度浮点型数据的直读处理", "双精度浮点型"),
    Fun00043("Func0004", "66-68", "双精度浮点型数据的直读处理", "双精度浮点型"),

    LINE("Func0010", "69", "YC参数线性处理公式", "双精度浮点型"),

    COMPLEMENT_CURVE("Func0010", "88", "YC参数线性处理公式", "双精度浮点型"),

    TEMPERATURE("Func0014", "84", "热敏电阻YC参数处理第一种公式", "双精度浮点型"),

    ;

    @JsonValue
    @EnumValue
    private final String type26;
    private final String aitType;
    private final String desc;
    private final String out;

    @JsonCreator
    public static YcFunctionTypeEnum getEnum(Integer rawValueType, Integer procId) {
        String checkAitType = String.format("%s-%s", rawValueType, procId);
        for (YcFunctionTypeEnum ety : YcFunctionTypeEnum.values()) {
            if (ety.getAitType().equals(checkAitType)
                    || ety.getAitType().equals(String.valueOf(procId))) {
                return ety;
            }
        }
        return null;
    }
}
