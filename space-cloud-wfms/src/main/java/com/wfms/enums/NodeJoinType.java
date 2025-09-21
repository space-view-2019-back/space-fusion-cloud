package com.wfms.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;


@Getter
@AllArgsConstructor
public enum NodeJoinType {

    JOIN_NODE(0, "节点关联节点"),
    JOIN_PROCESS(1, "节点关联流程"),
    NODE_JOIN(2, "被其他节点关联"),    //这个数据不入库，在节点关联计算时使用
    ;

    @Setter
    @EnumValue
    private Integer type;

    @Getter
    @Setter
    private String desc;

    @JsonCreator
    public static NodeJoinType getEnumByType(Integer type) {
        NodeJoinType[] enums = NodeJoinType.values();
        for (NodeJoinType temp : enums) {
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
