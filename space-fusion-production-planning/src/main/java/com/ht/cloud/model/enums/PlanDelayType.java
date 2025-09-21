package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum PlanDelayType {

    INPUT_CONDITION_INCOMPLETE(1, "输入条件不到位"),
    QUALITY_ISSUE(2, "质量问题"),
    TECHNICAL_STATUS_CHANGE(3, "技术状态更改"),
    UNREASONABLE_SCHEDULE(4, "计划时间安排不合理"),
    WORKLOAD_UNEXPECTED(5, "工作量超预期"),
    TASK_CONFLICT(6, "工作计划冲突（临时新增其他计划）"),
    OUTSOURCING_ISSUE(7, "外协问题"),
    OTHER(8, "其他"),
    ;

    ;

    @EnumValue
    @JsonValue
    private Integer status;

    private String desc;

    @JsonCreator
    public static PlanDelayType getEnum(Integer status) {
        PlanDelayType[] enums = PlanDelayType.values();
        for (PlanDelayType temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

}
