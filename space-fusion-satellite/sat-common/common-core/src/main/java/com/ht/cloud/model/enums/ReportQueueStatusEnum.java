package com.ht.cloud.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ReportQueueStatusEnum {

    //排队中
    QUEUING(0),
    //生成中
    GENERATING(1),
    //已完成
    COMPLETED(2),
    //失败
    FAILED(3),
    //已取消
    CANCELLED(4),
    ;

    @JsonValue
    @EnumValue
    private Integer type;

    @JsonCreator
    public static ReportQueueStatusEnum getEnum(Integer type) {
        ReportQueueStatusEnum[] enums = ReportQueueStatusEnum.values();
        for (ReportQueueStatusEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }

    public boolean isHandle() {
        return QUEUING.equals(this) || GENERATING.equals(this);
    }

}