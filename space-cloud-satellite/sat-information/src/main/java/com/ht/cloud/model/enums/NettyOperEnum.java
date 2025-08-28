package com.ht.cloud.model.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;


@Getter
@AllArgsConstructor
public enum NettyOperEnum {

    START(1, "启动"),
    STOP(2, "停止"),
    RETSART(3, "重启");

    private Integer type;
    private String desc;

    public static NettyOperEnum getEnum(Integer type) {
        NettyOperEnum[] enums = NettyOperEnum.values();
        for (NettyOperEnum temp : enums) {
            if (temp.getType().equals(type)) {
                return temp;
            }
        }
        return null;
    }
}
