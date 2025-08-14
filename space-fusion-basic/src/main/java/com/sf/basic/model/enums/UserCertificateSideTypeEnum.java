package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;


@Getter
@AllArgsConstructor
public enum UserCertificateSideTypeEnum {

    /**
     * 内部（需要复审）
     */
    INTERNAL(1, "内部"),

    /**
     * 外部
     */
    OUTSIDE(2, "外部");

    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static UserCertificateSideTypeEnum getEnumByType(Integer type) {
        UserCertificateSideTypeEnum[] enums = UserCertificateSideTypeEnum.values();
        for (UserCertificateSideTypeEnum temp : enums) {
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
    public static UserCertificateSideTypeEnum getEnumByDesc(String desc) {
        if (desc == null || desc.trim().isEmpty()) {
            return null;
        }
        UserCertificateSideTypeEnum[] enums = UserCertificateSideTypeEnum.values();
        for (UserCertificateSideTypeEnum temp : enums) {
            if (temp.getDesc().equals(desc.trim())) {
                return temp;
            }
        }
        return null;
    }
}
