package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum TrainingStatusEnum {

    /**
     * 0 - 未发布
     */
    UNPUBLISHED(0, "未发布"),


    /**
     * 1 - 已发布
     */
    PUBLISHED(1, "已发布"),

    /**
     * 2 - 已结束
     */
    END(2, "已结束"),

    /**
     * 3 - 已撤销
     */
    CANCEL(3, "已撤销");


    @EnumValue
    @JsonValue
    private final Integer status;   // 状态码

    private final String desc;   // 描述


    @JsonCreator
    public static TrainingStatusEnum getEnum(Integer status) {
        TrainingStatusEnum[] enums = TrainingStatusEnum.values();
        for (TrainingStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


    public boolean isOperate() {
        return PUBLISHED.equals(this) || CANCEL.equals(this);
    }

}
