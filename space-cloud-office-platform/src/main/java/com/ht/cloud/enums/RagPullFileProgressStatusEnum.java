package com.ht.cloud.enums;

import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 *
 */
@Getter
@AllArgsConstructor
public enum RagPullFileProgressStatusEnum {


    /**
     * 拉取中
     */
    PULLING(0, "拉取中"),

    /**
     * 拉取完成
     */
    PULL_COMPLETE(1, "拉取完成"),

    /**
     * 拉取失败
     */
    PULL_FAILED(-1, "拉取失败"),

    /**
     * 停止解析
     */
    STOP_PARSE(-2, "停止解析");


    @EnumValue
    @JsonValue
    private final Integer status;   // 类型

    private final String desc;   // 描述


    @JsonCreator
    public static RagPullFileProgressStatusEnum getEnum(Integer status) {
        RagPullFileProgressStatusEnum[] enums = RagPullFileProgressStatusEnum.values();
        for (RagPullFileProgressStatusEnum temp : enums) {
            if (temp.getStatus().equals(status)) {
                return temp;
            }
        }
        return null;
    }


}
