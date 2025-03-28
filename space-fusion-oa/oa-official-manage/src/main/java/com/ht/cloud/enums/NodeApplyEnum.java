package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ProcessApplyEnum {

    /**
     * 0 - 会签
     * 所有审批人同意才通过
     */
    REVOKED(0, "与签"),

    /**
     * 1 - 或签（）
     * 其中一名审批人拒绝或拒绝即可
     */
    UN_START(1, "或签");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static ProcessApplyEnum getEnum(Integer status) {
        ProcessApplyEnum[] enums = ProcessApplyEnum.values();
        for (ProcessApplyEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;


}
