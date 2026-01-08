package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum InstructionStageTypeEnum {

    BEFORE_JUDGE(1, "私有前判"),
    AFTER_JUDGE(2, "私有后判"),
    COMMON_BEFORE_JUDGE(3, "公共前判"),
    COMMON_AFTER_JUDGE(4, "公共后判");

    @JsonValue
    @EnumValue
    private Integer stageType;
    private String description;


    @JsonCreator
    public static InstructionStageTypeEnum getEnum(Integer stageType) {
        InstructionStageTypeEnum[] enums = InstructionStageTypeEnum.values();
        for (InstructionStageTypeEnum temp : enums) {
            if (temp.getStageType().equals(stageType)) {
                return temp;
            }
        }
        return null;
    }

}
