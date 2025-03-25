package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户状态Enum
 */
@Getter
@AllArgsConstructor
public enum UserStatusEnum {

    /**
     * 禁用状态
     */
    DISABLED(0, "禁用"),

    /**
     * 正常状态
     */
    ENABLED(1, "正常"),

    /**
     * 风险状态
     */
    RISKY(2, "风险");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static UserStatusEnum getEnumByType(Integer type) {
        UserStatusEnum[] enums = UserStatusEnum.values();
        for (UserStatusEnum temp : enums) {
            if (temp.type.equals(type)) {
                return temp;
            }
        }
        return null;
    }

    @JsonValue
    public Integer getType() {
        return type;
    }
}
