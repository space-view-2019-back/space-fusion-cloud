package com.wfms.enums;


import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum WebSocketPushEnum {


    WARN("warn", "预报");

    private String type;

    private String description;


    public static WebSocketPushEnum getEnum(String type) {
        WebSocketPushEnum[] enums = WebSocketPushEnum.values();
        for (WebSocketPushEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
