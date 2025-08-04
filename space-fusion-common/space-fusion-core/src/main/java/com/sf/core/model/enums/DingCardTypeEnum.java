package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum DingCardTypeEnum {

    /**
     * 流程卡片
     */
    PROCESS("PROCESS", "流程卡片"),


    /**
     * 科研生产计划
     */
    PRODUCTION_PLANNING("PRODUCTION_PLANNING", "科研生产计划"),


    /**
     * 培训计划
     */
    TRAINING_PLANNING("TRAINING_PLANNING", "培训计划"),

    /**
     * 数字化看板
     */
    DIGITAL_BOARD("DIGITAL_BOARD", "数字化看板"),

    ;

    @JsonValue
    @EnumValue
    private String type;

    private String desc;

    @JsonCreator
    public static DingCardTypeEnum getEnumByType(String type) {
        DingCardTypeEnum[] enums = DingCardTypeEnum.values();
        for (DingCardTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }


}
