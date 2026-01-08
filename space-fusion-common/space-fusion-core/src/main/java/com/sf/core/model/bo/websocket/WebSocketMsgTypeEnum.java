package com.sf.core.model.bo.websocket;


import com.baomidou.mybatisplus.annotation.EnumValue;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WebSocketMsgTypeEnum {

    /**
     * 推送WebSocket心跳
     */
    HEART(0, "心跳"),

    /**
     * 权限刷新
     */
    PERMISSION_REFRESH(1, "权限刷新"),

    /**
     * 遥测入境提醒
     */
    TELEMETRY_RECEIVE_START(2, "遥测入境提醒"),

    /**
     * 普通消息
     */
    COMMON_MESSAGE(3, "普通消息"),



    ;

    @JsonValue
    @EnumValue
    private Integer type;

    private String description;

    @JsonCreator
    public static WebSocketMsgTypeEnum Integer(Integer type) {
        WebSocketMsgTypeEnum[] enums = WebSocketMsgTypeEnum.values();
        for (WebSocketMsgTypeEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
