package com.sf.schedule.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum FormStatusEnum {

    /**
     * 0 - 草稿
     */
    DRAFT(0, "草稿"),


    /**
     * 1 - 已发布
     */
    RELEASED(1, "已发布"),


    /**
     * 2 - 已禁用
     */
    DISABLED(2, "已禁用");



    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static FormStatusEnum getEnum(Integer status) {
        FormStatusEnum[] enums = FormStatusEnum.values();
        for (FormStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
