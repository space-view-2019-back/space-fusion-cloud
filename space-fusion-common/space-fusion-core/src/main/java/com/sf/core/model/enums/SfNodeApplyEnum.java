package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SfNodeApplyEnum {

    /**
     * 0 - 会签
     * 所有审批人同意才通过
     */
    AND_APPLY(0, "与签"),

    /**
     * 1 - 或签
     * 其中一名审批人拒绝或拒绝即可
     */
    OR_APPLY(1, "或签"),

    /**
     * 2 - 抄送
     * 没有实际愿意，只做展示
     */
    CC(2, "抄送"),;


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static SfNodeApplyEnum getEnum(Integer status) {
        SfNodeApplyEnum[] enums = SfNodeApplyEnum.values();
        for (SfNodeApplyEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
