package com.ht.cloud.model.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum AitWebSocketTypeEnum {

    /**
     * 推送WebSocket心跳
     */
    HEART(0, "心跳"),
    /**
     * 推送指令更新情况
     */
    INSTRUCTION(1, "指令"),

    /**
     * 遥测包更新情况
     */
    PACKAGE(2, "遥测包"),

    /**
     * (延时)遥测包更新情况
     */
    DELAY_PACKAGE(21, "(延时)遥测包"),


    /**
     * 遥测帧数据
     */
    FRAME(3, "遥测帧数据"),

    /**
     * 遥测包数据
     */
    PACKAGE_DATA(4, "遥测包数据"),

    /**
     * (延时)遥测包数据
     */
    DELAY_PACKAGE_DATA(41, "(延时)遥测包数据"),

    /**
     *  自定义遥测参数(1245697_AD_AD0052)
     */
    CUSTOM_PARAM(5, "自定义遥测参数"),

    /**
     *  帧中断预警
     */
    FRAME_JUMP_ALERT(6, "帧中断预警"),
    ;

    @JsonValue
    @EnumValue
    private Integer type;

    private String description;

    @JsonCreator
    public static AitWebSocketTypeEnum Integer(Integer type) {
        AitWebSocketTypeEnum[] enums = AitWebSocketTypeEnum.values();
        for (AitWebSocketTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
