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
public enum WorkRecordType {

    NODE(1, "流程节点"),
    NODE_CUSTOM(2, "流程-自定义"),
    WORK_TYPE(0, "工作分类"),
    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static WorkRecordType getEnumByType(Integer type) {
        WorkRecordType[] enums = WorkRecordType.values();
        for (WorkRecordType temp : enums) {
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
