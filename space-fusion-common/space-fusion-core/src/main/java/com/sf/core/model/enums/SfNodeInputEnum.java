package com.sf.core.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum SfNodeInputEnum {

    /**
     * 0 - 提交者
     * 表示节点类型为提交者，通常是流程的发起人。
     */
    SUBMITTER(0,Boolean.FALSE),

    /**
     * 1 - 审批人（单选）
     * 表示节点类型为单选审批人，流程中只有一个审批人。
     */
    APPLY_SINGLE(1,Boolean.TRUE),

    /**
     * 2 - 审批人（多选）
     * 表示节点类型为多选审批人，流程中有多个审批人。
     */
    APPLY_MULTIPLE(2,Boolean.TRUE),

    /**
     * 3 - 审批人（默认多个）
     * 表示节点类型为默认多个审批人
     */
    APPLY_DEFAULT(3,Boolean.FALSE),

    /**
     * 4 - 抄送人（多选）
     * 表示节点类型为抄送人，无实际意义，不参与审批,追加在流程最后面
     */
    CC_USER(4,Boolean.TRUE),


    /**
     * 5 - 自定义关联审批
     * 当前节点审批人来源于数据关联，并审批通过时的标准，是否需要必填相关信息
     */
    CUSTOM_JOIN_APPLY(5,Boolean.TRUE),

    /**
     * 5 - 自定义关联审批通知
     * 当前节点审批人来源于数据关联，并审批通过时的标准，是否需要必填相关信息，该流程会发送卡片通知
     */
    CUSTOM_JOIN_APPLY_NOTIFY(6,Boolean.TRUE),

    /**
     * 6 - 远程审批人信息获取，通过confirm_info进行远程调用，并获取KEY信息
     */
    REMOTE_SERVICE_APPLY_NOTIFY(6,Boolean.TRUE),
    ;

    @EnumValue
    @JsonValue
    private final Integer type;   // 存储类型

    private final boolean input;   // 可输入

    @JsonCreator
    public static SfNodeInputEnum getEnum(Integer type) {
        SfNodeInputEnum[] enums = SfNodeInputEnum.values();
        for (SfNodeInputEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

}
