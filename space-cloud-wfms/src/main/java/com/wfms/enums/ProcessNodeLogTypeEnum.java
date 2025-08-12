package com.wfms.enums;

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
public enum ProcessNodeLogTypeEnum {

    HANDLE_USER_CHANGE(1, "责任人切换"),
    APPLY_USER_CHANGE(2, "审核人切换"),
    NODE_STATUS(3, "节点状态更改"),
    ACCESS_STATUS(4, "流程状态更改"),
    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static ProcessNodeLogTypeEnum getEnumByType(Integer type) {
        ProcessNodeLogTypeEnum[] enums = ProcessNodeLogTypeEnum.values();
        for (ProcessNodeLogTypeEnum temp : enums) {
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
