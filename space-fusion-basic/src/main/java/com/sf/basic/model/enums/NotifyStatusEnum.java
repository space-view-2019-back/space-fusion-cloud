package com.sf.basic.model.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum NotifyStatusEnum {

    /**
     * 0 - 未通知
     */
    NOT_NOTIFY(0, "未通知"),


    /**
     * 1 - 已通知
     */
    NOTIFIED(1, "已通知"),


    /**
     * 2 - 通知失败
     */
    NOTIFY_FAILED(2, "通知失败"),

    /**
     * 3 - 处理中
     */
    PROCESSING(3, "处理中"),

    ;

    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static NotifyStatusEnum getEnum(Integer status) {
        NotifyStatusEnum[] enums = NotifyStatusEnum.values();
        for (NotifyStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
