package com.sf.core.model.enums.wave;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SfFormStatusEnum {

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
    public static SfFormStatusEnum getEnum(Integer status) {
        SfFormStatusEnum[] enums = SfFormStatusEnum.values();
        for (SfFormStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
