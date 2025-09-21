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
public enum UserExtContractTypeEnum {

    /**
     * 劳动合同
     */
    CONTRACT_LABOR(1, "劳动合同"),


    /**
     * 劳务合同
     */
    CONTRACT_LABOR_SERVICE(2, "劳务合同"),


    /**
     * 实习合同
     */
    CONTRACT_INTERNSHIP(3, "实习合同"),

    /**
     * 其他合同
     */
    CONTRACT_OTHER(4, "其他合同"),
    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static UserExtContractTypeEnum getEnumByType(Integer type) {
        UserExtContractTypeEnum[] enums = UserExtContractTypeEnum.values();
        for (UserExtContractTypeEnum temp : enums) {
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

    /**
     * 根据中文描述获取枚举
     * @param desc 中文描述
     * @return 对应的枚举值
     */
    public static UserExtContractTypeEnum getEnumByDesc(String desc) {
        if (desc == null || desc.trim().isEmpty()) {
            return null;
        }
        UserExtContractTypeEnum[] enums = UserExtContractTypeEnum.values();
        for (UserExtContractTypeEnum temp : enums) {
            if (temp.getDesc().equals(desc.trim())) {
                return temp;
            }
        }
        return null;
    }
}
