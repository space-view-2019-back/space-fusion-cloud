package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum NodeInputEnum {

    /**
     * 0 - 提交者
     * 表示节点类型为提交者，通常是流程的发起人。
     */
    SUBMITTER(0),

    /**
     * 1 - 审批人（单选）
     * 表示节点类型为单选审批人，流程中只有一个审批人。
     */
    APPROVER_SINGLE(1),

    /**
     * 2 - 审批人（多选）
     * 表示节点类型为多选审批人，流程中有多个审批人。
     */
    APPROVER_MULTIPLE(2),

    /**
     * 3 - 审批人（默认单）
     * 表示节点类型为默认单个审批人，系统根据默认规则自动选择一个审批人。
     */
    APPROVER_DEFAULT_SINGLE(3);

    @EnumValue
    @JsonValue
    private final Integer type;   // 存储类型

    @JsonCreator
    public static NodeInputEnum getEnum(Integer type) {
        NodeInputEnum[] enums = NodeInputEnum.values();
        for (NodeInputEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public boolean isInput() {
        return APPROVER_SINGLE.equals(this) || APPROVER_MULTIPLE.equals(this);
    }
}
