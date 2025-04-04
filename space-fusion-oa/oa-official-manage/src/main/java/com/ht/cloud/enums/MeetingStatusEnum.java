package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum MeetingStatusEnum {


    /**
     * 0 - 编辑保存
     * 编辑保存
     */
    SUBMIT(0, "编辑保存", "未发起"),


    /**
     * 1 - 审批中
     * 审批中
     */
    PROCESSING(1, "审批中", "审批中"),

    /**
     * 20 - 审批完成
     * 审批完成
     */
    PROCESS_COMPLETED(20, "审批完成", "审批完成"),

    /**
     * 30 - 已拒绝
     * 会议流程已拒绝
     */
    REJECT(30, "在流程拒绝", "已拒绝"),

    /**
     * 99 - 撤销
     * 会议撤销
     */
    CANCEL(99, "撤销", "已取消");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述

    private final String webShow; // 前端描述


    @JsonCreator
    public static MeetingStatusEnum getEnum(Integer status) {
        MeetingStatusEnum[] enums = MeetingStatusEnum.values();
        for (MeetingStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }

    // isDone
    public boolean isDone() {
        return this.equals(PROCESS_COMPLETED) || this.equals(REJECT) || this.equals(CANCEL);
    }

}
