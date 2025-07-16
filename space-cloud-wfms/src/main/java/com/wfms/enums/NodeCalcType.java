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
public enum NodeCalcType {

    ACCESS_CALC(1, "接入状态计算"),
    WORK_TIME_CALC(2, "工期计算"),
    SHOW_LINK_LIST(3, "列表展示"),
    REMOVE_NODE(4, "节点删除计算"),
    QUEUE_CHANGE_CALC(5, "队列整体调整计算"),
    QUEUE_END_TIME_CHANGE_CALC(6, "队列整体调整计算(结束时间)"),
    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static NodeCalcType getEnumByType(Integer type) {
        NodeCalcType[] enums = NodeCalcType.values();
        for (NodeCalcType temp : enums) {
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
