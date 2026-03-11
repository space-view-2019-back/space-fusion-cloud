package com.ht.cloud.model.enums;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WebSocketPushTypeEnum {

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
     * 推送参数更新情况（适用自定义参数组合）
     */
    PARAM(3, "参数"),

    /**
     * 推送用户信息
     */
    USER(4, "用户"),

    /**
     * 推送圈次异常参数(订阅卫星ID)
     */
    TELEMETRY_ERROR_PARAM(5, "圈次异常参数"),
    /**
     * 推送参数判读规则变更信息
     */
    PARAM_RULE(6, "参数判读规则"),

    /**
     * 推送版本日志
     */
    RELEASE_LOG(7, "版本日志"),

    /**
     * 遥测指令图
     */
    TELEMETRY_QUALITY(8, "遥测指令图"),

    /**
     * 自定义遥测包
     * 算法计算得来
     */
    CUSTOM_PACKAGE(9, "自定义遥测包"),


//
//    /**
//     * 遥测包更新情况
//     */
//    PACKAGE_PLAYBACK("package_playback", "遥测包（回放）"),
//
//
//
//    /**
//     * 推送参数更新情况（适用自定义参数组合）
//     */
//    PARAM_PLAYBACK("param_playback", "参数（回放）"),

    ;

    @JsonValue
    @EnumValue
    private Integer type;

    private String description;

    @JsonCreator
    public static WebSocketPushTypeEnum Integer(Integer type) {
        WebSocketPushTypeEnum[] enums = WebSocketPushTypeEnum.values();
        for (WebSocketPushTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
