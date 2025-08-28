package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/**
 * 流程节点类型
 */
@Getter
@AllArgsConstructor
public enum ProcessNodeTypeEnum {

    TECHNOLOGY(1, "技术工作节点"),
    QUALITY(2, "质量工作节点"),
    MILEPOST(3, "里程碑");

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static ProcessNodeTypeEnum getEnumByType(Integer type) {
        ProcessNodeTypeEnum[] enums = ProcessNodeTypeEnum.values();
        for (ProcessNodeTypeEnum temp : enums) {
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
